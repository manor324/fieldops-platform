package com.fieldops;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WorkOrderWorkflowIntegrationTest extends AbstractIntegrationTest {

    private static final String ACME_HVAC_CATEGORY_ID = "c1000001-0000-0000-0000-000000000001";
    private static final String ACME_STAFF_MEMBERSHIP_ID = "aa000003-0000-0000-0000-000000000003";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    void fullWorkOrderLifecycleAndAuditHistory() throws Exception {
        MockHttpSession adminSession = loginAs("admin@acme.test");
        MockHttpSession managerSession = loginAs("manager@acme.test");
        MockHttpSession staffSession = loginAs("staff@acme.test");

        // 1. Validation failure on empty payload
        mockMvc.perform(post("/api/work-orders")
                        .with(csrf())
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","description":"","location":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());

        // 2. Admin creates an OPEN work order
        MvcResult createResult = mockMvc.perform(post("/api/work-orders")
                        .with(csrf())
                        .session(adminSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "AHU-3 Belt Replacement",
                                  "description": "Replace frayed drive belt on air handling unit 3.",
                                  "categoryId": "%s",
                                  "priority": "HIGH",
                                  "location": "Building C - Mechanical Room"
                                }
                                """.formatted(ACME_HVAC_CATEGORY_ID)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String workOrderId = created.get("id").asText();

        // 3. Invalid jump OPEN -> COMPLETED is rejected
        mockMvc.perform(post("/api/work-orders/" + workOrderId + "/transition")
                        .with(csrf())
                        .session(managerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetStatus":"COMPLETED"}
                                """))
                .andExpect(status().isBadRequest());

        // 4. Manager assigns to Samira (staff@acme.test) -> automatically moves to ASSIGNED
        mockMvc.perform(post("/api/work-orders/" + workOrderId + "/assign")
                        .with(csrf())
                        .session(managerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigneeMembershipId":"%s"}
                                """.formatted(ACME_STAFF_MEMBERSHIP_ID)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedToMembershipId").value(ACME_STAFF_MEMBERSHIP_ID));

        // 5. Staff transitions ASSIGNED -> IN_PROGRESS -> COMPLETED and adds a comment
        mockMvc.perform(post("/api/work-orders/" + workOrderId + "/transition")
                        .with(csrf())
                        .session(staffSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetStatus":"IN_PROGRESS","note":"Starting belt replacement"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/api/work-orders/" + workOrderId + "/comments")
                        .with(csrf())
                        .session(staffSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"body":"New belt tensioned and tested."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.body").value("New belt tensioned and tested."));

        mockMvc.perform(post("/api/work-orders/" + workOrderId + "/transition")
                        .with(csrf())
                        .session(staffSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"targetStatus":"COMPLETED"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // 6. Audit history contains all 5 events
        MvcResult activitiesResult = mockMvc.perform(get("/api/work-orders/" + workOrderId + "/activities")
                        .session(adminSession))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode activities = objectMapper.readTree(activitiesResult.getResponse().getContentAsString());
        assertThat(activities.size()).isEqualTo(5);

        // 7. Dashboard summary reflects database counts
        mockMvc.perform(get("/api/dashboard/summary").session(managerSession))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWorkOrders").isNumber())
                .andExpect(jsonPath("$.completedWorkOrders").isNumber())
                .andExpect(jsonPath("$.recentActivities").isArray());
    }
}
