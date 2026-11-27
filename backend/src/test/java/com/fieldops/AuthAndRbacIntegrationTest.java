package com.fieldops;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthAndRbacIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @Test
    void unauthenticatedAccessReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/work-orders")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/organisations/current")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginFailsWithWrongPasswordAndSucceedsWithValidCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@acme.test","password":"WrongPassword"}
                                """))
                .andExpect(status().isUnauthorized());

        MockHttpSession session = loginAs("admin@acme.test", "Password123!");

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@acme.test"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.organisationName").value("Acme Facilities"));

        mockMvc.perform(post("/api/auth/logout").with(csrf()).session(session))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void staffCannotPerformManagerOrAdminActions() throws Exception {
        MockHttpSession staffSession = loginAs("staff@acme.test", "Password123!");

        mockMvc.perform(post("/api/work-orders")
                        .with(csrf())
                        .session(staffSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Test","description":"Desc","categoryId":"c1000001-0000-0000-0000-000000000001","location":"Roof"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard/summary").session(staffSession))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/organisations/current")
                        .with(csrf())
                        .session(staffSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Hacked Org"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/audit").session(staffSession))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCannotPerformAdminOnlyActions() throws Exception {
        MockHttpSession managerSession = loginAs("manager@acme.test", "Password123!");

        mockMvc.perform(get("/api/dashboard/summary").session(managerSession))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/organisations/current")
                        .with(csrf())
                        .session(managerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Manager Rename"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/categories")
                        .with(csrf())
                        .session(managerSession)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"New Category"}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/audit").session(managerSession))
                .andExpect(status().isForbidden());
    }
}
