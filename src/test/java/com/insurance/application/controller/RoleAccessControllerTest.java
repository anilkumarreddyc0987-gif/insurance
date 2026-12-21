package com.insurance.application.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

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
import com.insurance.application.dto.Views.ReportData;
import com.insurance.application.service.ClaimService;
import com.insurance.application.service.ProviderService;
import com.insurance.application.service.ReportService;
import com.insurance.application.service.UserService;

/** Authorisation rules: who may reach admin and supervisor-only endpoints. */
@WebMvcTest({UserController.class, ReportController.class, ProviderController.class})
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class RoleAccessControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private ReportService reportService;
    @MockitoBean
    private ClaimService claimService;
    @MockitoBean
    private ProviderService providerService;

    @BeforeEach
    void stubs() {
        when(userService.listAll()).thenReturn(List.of());
        when(reportService.build(any(), any())).thenReturn(
                new ReportData(LocalDate.now().minusDays(1), LocalDate.now(), List.of(), List.of(), 0, 0));
    }

    @Test
    @WithMockUser(roles = "AGENT")
    @DisplayName("Agents cannot open user management or reports")
    void agentBlocked() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isForbidden());
        mockMvc.perform(get("/reports")).andExpect(status().isForbidden());
        mockMvc.perform(get("/reports/claims.csv").param("from", "2026-01-01").param("to", "2026-02-01"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "AGENT")
    @DisplayName("Agents cannot create providers or users even with a CSRF token")
    void agentCannotWrite() throws Exception {
        mockMvc.perform(post("/providers").with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(post("/users").with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(get("/providers/new")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SUPERVISOR")
    @DisplayName("Supervisors can see reports but not manage users")
    void supervisorReportsOnly() throws Exception {
        mockMvc.perform(get("/reports")).andExpect(status().isOk());
        mockMvc.perform(get("/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Administrators can open user management")
    void adminCanManageUsers() throws Exception {
        mockMvc.perform(get("/users")).andExpect(status().isOk());
        verify(userService).listAll();
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("A weak password is rejected by validation and no user is created")
    void weakPasswordRejected() throws Exception {
        mockMvc.perform(post("/users").with(csrf())
                        .param("username", "new.user").param("fullName", "New User")
                        .param("email", "new@example.com").param("password", "short").param("role", "AGENT"))
                .andExpect(status().isOk());
        verify(userService, never()).create(any());
    }
}
