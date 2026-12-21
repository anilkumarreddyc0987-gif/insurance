package com.insurance.application.controller;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.insurance.application.config.SecurityConfig;
import com.insurance.application.dto.Views.DashboardStats;
import com.insurance.application.service.DashboardService;

@WebMvcTest({LoginController.class, DashboardController.class})
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class LoginAndDashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DashboardService dashboardService;

    @BeforeEach
    void stubStats() {
        when(dashboardService.loadStats()).thenReturn(new DashboardStats(8, 7, 3, 1, 4, 1, 4,
                List.of(), List.of(), Map.of("SUBMITTED", 1L), Map.of("OPEN", 2L), 2, 1, List.of(), List.of()));
    }

    @Test
    @DisplayName("Login page is public")
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
    }

    @Test
    @DisplayName("Anonymous users are redirected to the login page")
    void dashboardRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "agent", roles = "AGENT")
    @DisplayName("Authenticated agent sees the dashboard with live figures")
    void agentCanOpenDashboard() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("dashboard"))
                .andExpect(model().attributeExists("stats"));
    }

    @Test
    @WithMockUser(username = "agent", roles = "AGENT")
    @DisplayName("POST without CSRF token is rejected")
    void postWithoutCsrfIsForbidden() throws Exception {
        mockMvc.perform(post("/logout")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "agent", roles = "AGENT")
    @DisplayName("Logout with CSRF token redirects to login")
    void logoutWithCsrfWorks() throws Exception {
        mockMvc.perform(post("/logout").with(csrf())).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?logout"));
    }
}
