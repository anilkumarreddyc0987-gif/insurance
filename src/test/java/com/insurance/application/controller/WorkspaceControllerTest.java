package com.insurance.application.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
import com.insurance.application.dto.Views.CustomerDetail;
import com.insurance.application.service.AuditService;
import com.insurance.application.service.CustomerService;
import com.insurance.application.service.PolicyService;
import com.insurance.application.service.ProductService;

/** Renders the customer pages (so template mistakes fail the build) and checks validation and auditing. */
@WebMvcTest(WorkspaceController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class WorkspaceControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CustomerService customerService;
    @MockitoBean
    private AuditService audit;
    @MockitoBean
    private PolicyService policyService;
    @MockitoBean
    private ProductService productService;

    @Test
    @WithMockUser(roles = {"AGENT", "SUPERVISOR"})
    @DisplayName("Agents and supervisors cannot create customers, vehicles or policies")
    void nonAdminsCannotInsertMasterData() throws Exception {
        mockMvc.perform(get("/workspace/customers/new")).andExpect(status().isForbidden());
        mockMvc.perform(post("/workspace/customers").with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(post("/workspace/customers/5/vehicles").with(csrf())).andExpect(status().isForbidden());
        mockMvc.perform(get("/workspace/customers/5/policies/new")).andExpect(status().isForbidden());
        mockMvc.perform(post("/workspace/customers/5/policies").with(csrf())).andExpect(status().isForbidden());
        verify(customerService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "AGENT")
    @DisplayName("Agents can still edit contact details")
    void agentsCanEditContactDetails() throws Exception {
        when(customerService.getForm(5L)).thenReturn(new com.insurance.application.dto.CustomerForm());
        mockMvc.perform(get("/workspace/customers/5/edit")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The new customer form renders")
    void newCustomerFormRenders() throws Exception {
        mockMvc.perform(get("/workspace/customers/new")).andExpect(status().isOk())
                .andExpect(view().name("workspace/customer-form"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The add insurance page lists the catalogue by insurance type")
    void policyFormRenders() throws Exception {
        when(customerService.getDetail(5L)).thenReturn(new CustomerDetail(5L, "CUST-1", "Test Person", "07700 900000",
                "test.person@example.com", "1 Example Road, Leeds, LS1 1AA", List.of(),
                List.of(new com.insurance.application.dto.Views.VehicleView(3L, "AB21 CDE", "Ford Focus", 2021, "Blue")), 0, 0));
        when(productService.listActive()).thenReturn(List.of(
                new com.insurance.application.dto.Views.ProductView(1L, "MOTOR-STANDARD",
                        com.insurance.application.enums.InsuranceCategory.VEHICLE, "Motor Standard", "Accident and theft",
                        List.of("THEFT"), List.of(), java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, 12, true),
                new com.insurance.application.dto.Views.ProductView(2L, "HEALTH-ESSENTIAL",
                        com.insurance.application.enums.InsuranceCategory.HEALTH, "Health Essential", "Hospital stays",
                        List.of("INPATIENT"), List.of(), java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, 12, true)));
        mockMvc.perform(get("/workspace/customers/5/policies/new")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("AB21 CDE")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Motor Standard")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Health insurance")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<strong>2</strong> products across")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("The registration form shows how many insurance types and products are provided")
    void registrationShowsCatalogue() throws Exception {
        when(productService.listActive()).thenReturn(List.of(
                new com.insurance.application.dto.Views.ProductView(2L, "HEALTH-ESSENTIAL",
                        com.insurance.application.enums.InsuranceCategory.HEALTH, "Health Essential", "Hospital stays",
                        List.of("INPATIENT"), List.of(), java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, java.math.BigDecimal.TEN, 12, true)));
        mockMvc.perform(get("/workspace/customers/new")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 products across 1 insurance types")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Health insurance")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Invalid customer details are rejected and nothing is saved")
    void invalidCustomerRejected() throws Exception {
        mockMvc.perform(post("/workspace/customers").with(csrf()).param("firstName", "").param("email", "not-an-email"))
                .andExpect(status().isOk()).andExpect(view().name("workspace/customer-form"));
        verify(customerService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Valid customer details create the customer and redirect to the profile")
    void validCustomerCreated() throws Exception {
        when(customerService.create(any())).thenReturn(42L);
        mockMvc.perform(post("/workspace/customers").with(csrf())
                        .param("firstName", "Test").param("lastName", "Person").param("mobile", "07700 900000")
                        .param("email", "test.person@example.com").param("addressLine", "1 Example Road")
                        .param("city", "Leeds").param("postalCode", "LS1 1AA"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/workspace/customers/42"));
    }

    @Test
    @WithMockUser(roles = "AGENT")
    @DisplayName("Opening a customer profile renders it and is audited")
    void profileRendersAndIsAudited() throws Exception {
        when(customerService.getDetail(5L)).thenReturn(new CustomerDetail(5L, "CUST-1", "Test Person", "07700 900000",
                "test.person@example.com", "1 Example Road, Leeds, LS1 1AA", List.of(), List.of(), 0, 0));
        mockMvc.perform(get("/workspace/customers/5")).andExpect(status().isOk())
                .andExpect(view().name("workspace/customer"));
        verify(audit).log("CUSTOMER_VIEWED", "Customer", 5L, null);
    }

    @Test
    @DisplayName("Creating a customer without signing in is refused")
    void anonymousRefused() throws Exception {
        mockMvc.perform(post("/workspace/customers").with(csrf())).andExpect(status().is3xxRedirection());
    }
}
