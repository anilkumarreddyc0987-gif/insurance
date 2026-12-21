package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.insurance.application.config.EligibilityProperties;
import com.insurance.application.dto.ClaimForm;
import com.insurance.application.dto.ClaimStatusForm;
import com.insurance.application.entity.Claim;
import com.insurance.application.entity.Customer;
import com.insurance.application.entity.Policy;
import com.insurance.application.entity.Vehicle;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.enums.EligibilityResult;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.enums.ServiceType;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.repository.*;
import com.insurance.application.service.impl.ClaimServiceImpl;
import com.insurance.application.service.impl.DocumentStorage;
import com.insurance.application.service.impl.EligibilityEngine;

/** Phase 2 rules: eligibility is enforced at registration, duplicates are refused, payouts are capped. */
class ClaimRegistrationTest {

    private final ClaimRepository claims = mock(ClaimRepository.class);
    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final PolicyRepository policies = mock(PolicyRepository.class);
    private final VehicleRepository vehicles = mock(VehicleRepository.class);
    private final ClaimStatusHistoryRepository history = mock(ClaimStatusHistoryRepository.class);
    private ClaimServiceImpl service;
    private Policy policy;

    @BeforeEach
    void setUp() {
        service = new ClaimServiceImpl(claims, customers, policies, vehicles, mock(UserRepository.class), history,
                mock(ClaimDocumentRepository.class), mock(DocumentStorage.class), mock(AuditService.class),
                new EligibilityEngine(new EligibilityProperties(2, 30)));

        Customer customer = Customer.create();
        ReflectionTestUtils.setField(customer, "id", 1L);
        Vehicle vehicle = Vehicle.create();
        ReflectionTestUtils.setField(vehicle, "id", 3L);
        policy = Policy.create();
        ReflectionTestUtils.setField(policy, "id", 2L);
        policy.setCustomer(customer);
        policy.setStatus(PolicyStatus.ACTIVE);
        policy.setPaymentStatus(PaymentStatus.PAID);
        policy.setStartDate(LocalDate.now().minusMonths(3));
        policy.setExpiryDate(LocalDate.now().plusMonths(9));
        policy.setCoverageTypes("ACCIDENT_REPAIR,THEFT");
        policy.setExclusions("WINDSCREEN");
        policy.setDeductible(new BigDecimal("100"));
        policy.setCoverageLimit(new BigDecimal("10000"));
        policy.setVehicles(Set.of(vehicle));

        when(customers.findById(1L)).thenReturn(Optional.of(customer));
        when(policies.findById(2L)).thenReturn(Optional.of(policy));
        when(vehicles.findById(3L)).thenReturn(Optional.of(vehicle));
        when(claims.save(any(Claim.class))).thenAnswer(inv -> {
            Claim saved = inv.getArgument(0, Claim.class);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "agent", "n/a", java.util.List.of(new SimpleGrantedAuthority("ROLE_AGENT"))));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private ClaimForm form(ServiceType type) {
        ClaimForm f = new ClaimForm();
        f.setCustomerId(1L);
        f.setPolicyId(2L);
        f.setVehicleId(3L);
        f.setServiceType(type);
        f.setIncidentDate(LocalDate.now().minusDays(5));
        f.setDescription("Example incident");
        f.setRequestedAmount(new BigDecimal("500"));
        return f;
    }

    @Test
    @DisplayName("An eligible claim is registered with its cover type and eligibility result stored")
    void eligibleClaimIsRegistered() {
        service.register(form(ServiceType.ACCIDENT_REPAIR));
        ArgumentCaptor<Claim> captor = ArgumentCaptor.forClass(Claim.class);
        verify(claims).save(captor.capture());
        assertThat(captor.getValue().getServiceType()).isEqualTo(ServiceType.ACCIDENT_REPAIR);
        assertThat(captor.getValue().getEligibilityResult()).isEqualTo(EligibilityResult.ELIGIBLE);
        assertThat(captor.getValue().getClaimNumber()).isEqualTo("CLM-000011");
    }

    @Test
    @DisplayName("Cover that is excluded or not included is refused with the reason")
    void uncoveredServiceIsRefused() {
        assertThatThrownBy(() -> service.register(form(ServiceType.WINDSCREEN)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("exclusion");
        assertThatThrownBy(() -> service.register(form(ServiceType.TOWING)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("not included");
        verify(claims, never()).save(any());
    }

    @Test
    @DisplayName("Overdue premium blocks registration")
    void overduePremiumIsRefused() {
        policy.setPaymentStatus(PaymentStatus.OVERDUE);
        assertThatThrownBy(() -> service.register(form(ServiceType.THEFT)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("overdue");
    }

    @Test
    @DisplayName("A second claim for the same vehicle and incident date is refused")
    void duplicateIsRefused() {
        when(claims.existsByVehicleIdAndIncidentDateAndStatusNotIn(anyLong(), any(), any())).thenReturn(true);
        assertThatThrownBy(() -> service.register(form(ServiceType.THEFT)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("already exists");
        verify(claims, never()).save(any());
    }

    @Test
    @DisplayName("Many open claims register but are flagged for review")
    void manyOpenClaimsAreFlagged() {
        when(claims.countOpenByPolicy(2L)).thenReturn(2L);
        service.register(form(ServiceType.THEFT));
        ArgumentCaptor<Claim> captor = ArgumentCaptor.forClass(Claim.class);
        verify(claims).save(captor.capture());
        assertThat(captor.getValue().getEligibilityResult()).isEqualTo(EligibilityResult.PENDING_REVIEW);
    }

    @Test
    @DisplayName("Approval cannot take total payouts on the policy above the coverage limit")
    void cumulativePayoutIsCapped() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "sue", "n/a", java.util.List.of(new SimpleGrantedAuthority("ROLE_SUPERVISOR"))));
        Claim claim = Claim.create();
        ReflectionTestUtils.setField(claim, "id", 7L);
        claim.setStatus(ClaimStatus.UNDER_REVIEW);
        claim.setPolicy(policy);
        claim.setRequestedAmount(new BigDecimal("5000"));
        when(claims.findById(7L)).thenReturn(Optional.of(claim));
        when(claims.sumCommittedByPolicy(2L, 7L)).thenReturn(new BigDecimal("8000"));

        ClaimStatusForm f = new ClaimStatusForm();
        f.setNewStatus(ClaimStatus.APPROVED);
        f.setApprovedAmount(new BigDecimal("3000"));
        assertThatThrownBy(() -> service.changeStatus(7L, f))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("total payouts");

        f.setApprovedAmount(new BigDecimal("2000"));
        service.changeStatus(7L, f);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
    }
}
