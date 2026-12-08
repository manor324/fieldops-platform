package com.fieldops;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fieldops.audit.AuditRepository;
import com.fieldops.audit.AuditService;
import com.fieldops.auth.AuthenticatedMember;
import com.fieldops.organisation.Membership;
import com.fieldops.organisation.MembershipRepository;
import com.fieldops.workorder.WorkOrder;
import com.fieldops.workorder.WorkOrderDtos;
import com.fieldops.workorder.WorkOrderPriority;
import com.fieldops.workorder.WorkOrderRepository;
import com.fieldops.workorder.WorkOrderService;
import com.fieldops.workorder.WorkOrderStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConcurrencyAndRollbackIntegrationTest extends AbstractIntegrationTest {

    private static final UUID ACME_ORG_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ACME_ADMIN_MEMBERSHIP_ID = UUID.fromString("aa000001-0000-0000-0000-000000000001");
    private static final UUID ACME_HVAC_CATEGORY_ID = UUID.fromString("c1000001-0000-0000-0000-000000000001");
    private static final UUID ACME_OPEN_WORK_ORDER_ID = UUID.fromString("d1000001-0000-0000-0000-000000000001");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WorkOrderRepository workOrderRepository;

    @Autowired
    private AuditRepository auditRepository;

    @Autowired
    private MembershipRepository membershipRepository;

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private AuditService auditService;

    private MockHttpSession loginAs(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Password123!"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void concurrentJpaUpdatesTriggerOptimisticLockingFailureWithoutLostUpdate() {
        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        // Create a dedicated work order so seeded records are unaffected
        UUID woId = txTemplate.execute(status -> {
            Membership admin = membershipRepository
                    .findByIdAndOrganisationId(ACME_ADMIN_MEMBERSHIP_ID, ACME_ORG_ID)
                    .orElseThrow();
            WorkOrder wo = workOrderRepository.findByIdAndOrganisationId(ACME_OPEN_WORK_ORDER_ID, ACME_ORG_ID)
                    .orElseThrow();

            WorkOrder copy = new WorkOrder();
            copy.setOrganisation(admin.getOrganisation());
            copy.setCategory(wo.getCategory());
            copy.setCreatedByMembership(admin);
            copy.setTitle("Optimistic Lock Target");
            copy.setDescription("Initial description");
            copy.setPriority(WorkOrderPriority.MEDIUM);
            copy.setStatus(WorkOrderStatus.OPEN);
            copy.setLocation("Plant Room");
            return workOrderRepository.saveAndFlush(copy).getId();
        });

        // Two readers observe the same entity state at version 0
        WorkOrder readerOneSnapshot = txTemplate.execute(status ->
                workOrderRepository.findByIdAndOrganisationId(woId, ACME_ORG_ID).orElseThrow());
        WorkOrder readerTwoSnapshot = txTemplate.execute(status ->
                workOrderRepository.findByIdAndOrganisationId(woId, ACME_ORG_ID).orElseThrow());

        assertThat(readerOneSnapshot.getVersion()).isEqualTo(0L);
        assertThat(readerTwoSnapshot.getVersion()).isEqualTo(0L);

        // First writer commits and increments version to 1
        txTemplate.executeWithoutResult(status -> {
            readerOneSnapshot.setTitle("Winner Update");
            workOrderRepository.saveAndFlush(readerOneSnapshot);
        });

        // Second writer with stale version 0 fails with ObjectOptimisticLockingFailureException
        assertThatThrownBy(() -> txTemplate.executeWithoutResult(status -> {
            readerTwoSnapshot.setTitle("Stale Lost Update");
            workOrderRepository.saveAndFlush(readerTwoSnapshot);
        })).isInstanceOf(ObjectOptimisticLockingFailureException.class);

        WorkOrder persisted = workOrderRepository.findByIdAndOrganisationId(woId, ACME_ORG_ID).orElseThrow();
        assertThat(persisted.getTitle()).isEqualTo("Winner Update");
        assertThat(persisted.getVersion()).isEqualTo(1L);
    }

    @Test
    void httpPatchWithStaleVersionReturns409Conflict() throws Exception {
        MockHttpSession adminSession = loginAs("admin@acme.test");

        MvcResult createResult = mockMvc.perform(post("/api/work-orders")
                        .with(csrf())
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "HTTP Version Check",
                                  "description": "Verify 409 on stale version",
                                  "categoryId": "%s",
                                  "priority": "MEDIUM",
                                  "location": "Bay 1"
                                }
                                """.formatted(ACME_HVAC_CATEGORY_ID)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String workOrderId = created.get("id").asText();
        long initialVersion = created.get("version").asLong();

        // First update succeeds and advances version
        mockMvc.perform(patch("/api/work-orders/" + workOrderId)
                        .with(csrf())
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Updated Title v1","version":%d}
                                """.formatted(initialVersion)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title v1"))
                .andExpect(jsonPath("$.version").value(initialVersion + 1));

        // Second update using stale initialVersion returns 409 Conflict
        mockMvc.perform(patch("/api/work-orders/" + workOrderId)
                        .with(csrf())
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Stale Overwrite","version":%d}
                                """.formatted(initialVersion)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(get("/api/work-orders/" + workOrderId).session(adminSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title v1"));
    }

    @Test
    void midOperationFailureRollsBackWorkOrderAndAuditWritesAtomically() {
        long workOrderCountBefore = workOrderRepository.countByOrganisationId(ACME_ORG_ID);
        long auditCountBefore = auditRepository.count();

        Membership admin = membershipRepository
                .findByIdAndOrganisationId(ACME_ADMIN_MEMBERSHIP_ID, ACME_ORG_ID)
                .orElseThrow();
        AuthenticatedMember principal = new AuthenticatedMember(admin);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        try {
            doThrow(new RuntimeException("Simulated audit failure"))
                    .when(auditService)
                    .record(any(), any(), any(), any(), any(), any());

            WorkOrderDtos.CreateWorkOrderRequest request = new WorkOrderDtos.CreateWorkOrderRequest(
                    "Should Roll Back",
                    "Must not persist without audit event",
                    ACME_HVAC_CATEGORY_ID,
                    WorkOrderPriority.HIGH,
                    "Boiler Room",
                    null,
                    null
            );

            assertThatThrownBy(() -> workOrderService.create(request))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("Simulated audit failure");

            assertThat(workOrderRepository.countByOrganisationId(ACME_ORG_ID)).isEqualTo(workOrderCountBefore);
            assertThat(auditRepository.count()).isEqualTo(auditCountBefore);

            // Verify transition also rolls back cleanly on mid-transaction failure
            WorkOrder beforeTransition = workOrderRepository
                    .findByIdAndOrganisationId(ACME_OPEN_WORK_ORDER_ID, ACME_ORG_ID)
                    .orElseThrow();
            WorkOrderStatus originalStatus = beforeTransition.getStatus();

            WorkOrderDtos.TransitionWorkOrderRequest transitionReq =
                    new WorkOrderDtos.TransitionWorkOrderRequest(WorkOrderStatus.CANCELLED, "rollback test", null);

            assertThatThrownBy(() -> workOrderService.transition(ACME_OPEN_WORK_ORDER_ID, transitionReq))
                    .isInstanceOf(RuntimeException.class);

            WorkOrder afterRollback = workOrderRepository
                    .findByIdAndOrganisationId(ACME_OPEN_WORK_ORDER_ID, ACME_ORG_ID)
                    .orElseThrow();
            assertThat(afterRollback.getStatus()).isEqualTo(originalStatus);
        } finally {
            reset(auditService);
            SecurityContextHolder.clearContext();
        }
    }
}
