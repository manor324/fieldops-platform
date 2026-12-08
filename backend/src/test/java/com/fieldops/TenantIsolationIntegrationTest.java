package com.fieldops;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TenantIsolationIntegrationTest extends AbstractIntegrationTest {

    private static final String ACME_WORK_ORDER_ID = "d1000001-0000-0000-0000-000000000001";
    private static final String ACME_CATEGORY_ID = "c1000001-0000-0000-0000-000000000001";
    private static final String ACME_STAFF_MEMBERSHIP_ID = "aa000003-0000-0000-0000-000000000003";
    private static final String NORTHSTAR_WORK_ORDER_ID = "d2000001-0000-0000-0000-000000000001";
    private static final String NORTHSTAR_STAFF_MEMBERSHIP_ID = "bb000002-0000-0000-0000-000000000002";

    @Autowired
    private MockMvc mockMvc;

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
    void userCanReadOwnOrganisationRecordsAndCannotReadOtherOrganisationRecords() throws Exception {
        MockHttpSession acmeAdmin = loginAs("admin@acme.test");
        MockHttpSession northstarAdmin = loginAs("admin@northstar.test");

        mockMvc.perform(get("/api/work-orders/" + ACME_WORK_ORDER_ID).session(acmeAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ACME_WORK_ORDER_ID));

        mockMvc.perform(get("/api/work-orders/" + ACME_WORK_ORDER_ID).session(northstarAdmin))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/work-orders").session(northstarAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", everyItem(not(ACME_WORK_ORDER_ID))));
    }

    @Test
    void crossTenantMutationsAndAssignmentsAreRejected() throws Exception {
        MockHttpSession northstarAdmin = loginAs("admin@northstar.test");
        MockHttpSession acmeAdmin = loginAs("admin@acme.test");

        mockMvc.perform(patch("/api/work-orders/" + ACME_WORK_ORDER_ID)
                        .with(csrf())
                        .session(northstarAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Cross-tenant tamper"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/work-orders/" + ACME_WORK_ORDER_ID + "/transition")
                        .with(csrf())
                        .session(northstarAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetStatus":"CANCELLED"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/work-orders/" + ACME_WORK_ORDER_ID + "/comments")
                        .with(csrf())
                        .session(northstarAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"Cross-tenant comment"}
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/work-orders/" + ACME_WORK_ORDER_ID + "/assign")
                        .with(csrf())
                        .session(acmeAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigneeMembershipId":"%s"}
                                """.formatted(NORTHSTAR_STAFF_MEMBERSHIP_ID)))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/categories/" + ACME_CATEGORY_ID)
                        .with(csrf())
                        .session(northstarAdmin))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/organisations/current/members/" + ACME_STAFF_MEMBERSHIP_ID)
                        .with(csrf())
                        .session(northstarAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void clientSuppliedOrganisationIdDoesNotBypassIsolation() throws Exception {
        MockHttpSession northstarAdmin = loginAs("admin@northstar.test");

        mockMvc.perform(get("/api/work-orders/" + ACME_WORK_ORDER_ID)
                        .session(northstarAdmin)
                        .header("X-Organisation-Id", "11111111-1111-1111-1111-111111111111")
                        .queryParam("organisationId", "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isNotFound());

        // Body-injected organisation_id / organisationId cannot create a work order under Acme or use Acme's category
        mockMvc.perform(post("/api/work-orders")
                        .with(csrf())
                        .session(northstarAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "organisationId": "11111111-1111-1111-1111-111111111111",
                                  "organisation_id": "11111111-1111-1111-1111-111111111111",
                                  "title": "Cross-Tenant Injection",
                                  "description": "Should be rejected",
                                  "categoryId": "%s",
                                  "location": "Unknown"
                                }
                                """.formatted(ACME_CATEGORY_ID)))
                .andExpect(status().isNotFound());

        // Northstar admin listing endpoints must never leak Acme data
        mockMvc.perform(get("/api/categories").session(northstarAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", everyItem(not(ACME_CATEGORY_ID))));

        mockMvc.perform(get("/api/organisations/current/members").session(northstarAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].membershipId", everyItem(not(ACME_STAFF_MEMBERSHIP_ID))));

        mockMvc.perform(get("/api/work-orders/" + NORTHSTAR_WORK_ORDER_ID).session(northstarAdmin))
                .andExpect(status().isOk());
    }
}
