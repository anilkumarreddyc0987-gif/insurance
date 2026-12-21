package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.insurance.application.dto.ClaimStatusForm;
import com.insurance.application.entity.Claim;
import com.insurance.application.entity.ClaimStatusHistory;
import com.insurance.application.entity.Policy;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.exception.BusinessRuleException;
import com.insurance.application.repository.*;
import com.insurance.application.service.impl.ClaimServiceImpl;
import com.insurance.application.service.impl.DocumentStorage;

class ClaimServiceImplTest {

    private final ClaimRepository claims = mock(ClaimRepository.class);
    private final ClaimStatusHistoryRepository history = mock(ClaimStatusHistoryRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private ClaimServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ClaimServiceImpl(claims, mock(CustomerRepository.class), mock(PolicyRepository.class),
                mock(VehicleRepository.class), mock(UserRepository.class), history,
                mock(ClaimDocumentRepository.class), mock(DocumentStorage.class), audit,
                mock(com.insurance.application.service.impl.EligibilityEngine.class));
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private void signInAs(String user, String... roles) {
        var authorities = Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user, "n/a", authorities));
    }

    private Claim claimIn(ClaimStatus status) {
        Claim claim = Claim.create();
        ReflectionTestUtils.setField(claim, "id", 7L);
        claim.setClaimNumber("CLM-000007");
        claim.setStatus(status);
        Policy policy = Policy.create();
        policy.setCoverageLimit(new BigDecimal("10000"));
        claim.setPolicy(policy);
        when(claims.findById(7L)).thenReturn(Optional.of(claim));
        return claim;
    }

    private ClaimStatusForm form(ClaimStatus to, String amount, String remarks) {
        ClaimStatusForm f = new ClaimStatusForm();
        f.setNewStatus(to);
        f.setApprovedAmount(amount == null ? null : new BigDecimal(amount));
        f.setRemarks(remarks);
        return f;
    }

    @Test
    @DisplayName("An agent cannot approve a claim")
    void agentCannotApprove() {
        signInAs("agent", "AGENT");
        Claim claim = claimIn(ClaimStatus.UNDER_REVIEW);
        assertThatThrownBy(() -> service.changeStatus(7L, form(ClaimStatus.APPROVED, "500", null)))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    @DisplayName("An agent cannot reject a claim")
    void agentCannotReject() {
        signInAs("agent", "AGENT");
        claimIn(ClaimStatus.UNDER_REVIEW);
        assertThatThrownBy(() -> service.changeStatus(7L, form(ClaimStatus.REJECTED, null, "no")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("A supervisor can approve, which records the amount and a history entry with the user")
    void supervisorApproves() {
        signInAs("sue", "SUPERVISOR");
        Claim claim = claimIn(ClaimStatus.UNDER_REVIEW);
        service.changeStatus(7L, form(ClaimStatus.APPROVED, "500.00", "Looks fine"));

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        assertThat(claim.getApprovedAmount()).isEqualByComparingTo("500.00");
        ArgumentCaptor<ClaimStatusHistory> captor = ArgumentCaptor.forClass(ClaimStatusHistory.class);
        verify(history).save(captor.capture());
        assertThat(captor.getValue().getChangedBy()).isEqualTo("sue");
        assertThat(captor.getValue().getFromStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
        assertThat(captor.getValue().getToStatus()).isEqualTo(ClaimStatus.APPROVED);
        verify(audit).log(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Approval needs an amount within the coverage limit")
    void approvalAmountRules() {
        signInAs("sue", "SUPERVISOR");
        claimIn(ClaimStatus.UNDER_REVIEW);
        assertThatThrownBy(() -> service.changeStatus(7L, form(ClaimStatus.APPROVED, null, null)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.changeStatus(7L, form(ClaimStatus.APPROVED, "999999", null)))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("coverage limit");
    }

    @Test
    @DisplayName("Illegal transitions are refused and nothing is saved")
    void illegalTransition() {
        signInAs("sue", "SUPERVISOR");
        Claim claim = claimIn(ClaimStatus.SUBMITTED);
        assertThatThrownBy(() -> service.changeStatus(7L, form(ClaimStatus.APPROVED, "500", null)))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.SUBMITTED);
        verify(history, never()).save(any());
    }

    @Test
    @DisplayName("Rejecting requires remarks")
    void rejectNeedsRemarks() {
        signInAs("sue", "SUPERVISOR");
        claimIn(ClaimStatus.UNDER_REVIEW);
        assertThatThrownBy(() -> service.changeStatus(7L, form(ClaimStatus.REJECTED, null, "  ")))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("Remarks");
    }

    @Test
    @DisplayName("An agent can move a submitted claim to under review")
    void agentCanStartReview() {
        signInAs("agent", "AGENT");
        Claim claim = claimIn(ClaimStatus.SUBMITTED);
        service.changeStatus(7L, form(ClaimStatus.UNDER_REVIEW, null, null));
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    @DisplayName("Remarks accumulate with the author and earlier text is kept")
    void remarksAppend() {
        signInAs("agent", "AGENT");
        Claim claim = claimIn(ClaimStatus.SUBMITTED);
        service.addRemark(7L, "first");
        service.addRemark(7L, "second");
        assertThat(claim.getInternalRemarks()).contains("first").contains("second").contains("agent");
        assertThat(List.of(claim.getInternalRemarks().split("\n"))).hasSize(2);
    }
}
