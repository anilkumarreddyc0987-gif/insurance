package com.insurance.application.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
import com.insurance.application.dto.Views.ClaimDetail;
import com.insurance.application.dto.Views.CustomerDetail;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.enums.EligibilityResult;
import com.insurance.application.enums.ServiceType;
import com.insurance.application.service.ClaimService;
import com.insurance.application.service.CustomerService;
import com.insurance.application.service.UserService;

/** Renders the claim pages so a broken template expression fails the build instead of the user's screen. */
@WebMvcTest(ClaimController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class ClaimPagesRenderTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private ClaimService claimService;
    @MockitoBean
    private CustomerService customerService;
    @MockitoBean
    private UserService userService;

    @Test
    @WithMockUser(roles = "AGENT")
    @DisplayName("The register claim form shows the cover type selector")
    void formRenders() throws Exception {
        when(customerService.getDetail(5L)).thenReturn(new CustomerDetail(5L, "CUST-1", "Test Person", "07700 900000",
                "test.person@example.com", "1 Example Road, Leeds, LS1 1AA", List.of(), List.of(), 0, 0));
        mockMvc.perform(get("/claims/new").param("customerId", "5")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Cover being claimed")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Accident Repair")));
    }

    @Test
    @WithMockUser(roles = "SUPERVISOR")
    @DisplayName("The claim page shows eligibility, deductible and net payable")
    void detailRenders() throws Exception {
        when(claimService.getDetail(9L)).thenReturn(new ClaimDetail(9L, "CLM-000009", 5L, "CUST-1", "Test Person",
                "POL-1", "AB21 CDE", "Ford Focus", LocalDate.now().minusDays(3), "Example", new BigDecimal("900"),
                new BigDecimal("800"), ClaimStatus.APPROVED, null, null, null, LocalDateTime.now(), List.of(), List.of(),
                List.of(ClaimStatus.SETTLED), true, ServiceType.ACCIDENT_REPAIR, EligibilityResult.PENDING_REVIEW,
                new BigDecimal("100"), new BigDecimal("700")));
        when(userService.assignees()).thenReturn(List.of());
        mockMvc.perform(get("/claims/9")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Net payable after deductible")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PENDING REVIEW")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("700.00")));
    }
}
