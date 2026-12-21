package com.insurance.application.service.impl;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.dto.Views.DashboardStats;
import com.insurance.application.util.CurrentUser;
import com.insurance.application.enums.ClaimStatus;
import com.insurance.application.enums.InteractionStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.repository.ClaimRepository;
import com.insurance.application.repository.CustomerRepository;
import com.insurance.application.repository.InteractionRepository;
import com.insurance.application.repository.PolicyRepository;
import com.insurance.application.service.DashboardService;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final CustomerRepository customers;
    private final PolicyRepository policies;
    private final ClaimRepository claims;
    private final InteractionRepository interactions;

    public DashboardServiceImpl(CustomerRepository customers, PolicyRepository policies, ClaimRepository claims,
                                InteractionRepository interactions) {
        this.customers = customers;
        this.policies = policies;
        this.claims = claims;
        this.interactions = interactions;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardStats loadStats() {
        Map<String, Long> claimsByStatus = new LinkedHashMap<>();
        for (ClaimStatus s : ClaimStatus.values()) {
            claimsByStatus.put(s.name(), claims.countByStatus(s));
        }
        Map<String, Long> interactionsByStatus = new LinkedHashMap<>();
        for (InteractionStatus s : InteractionStatus.values()) {
            interactionsByStatus.put(s.name(), interactions.countByStatus(s));
        }
        long pending = claimsByStatus.get("SUBMITTED") + claimsByStatus.get("UNDER_REVIEW")
                + claimsByStatus.get("ADDITIONAL_INFORMATION_REQUIRED");
        long open = interactionsByStatus.get("OPEN") + interactionsByStatus.get("IN_PROGRESS")
                + interactionsByStatus.get("WAITING_FOR_CUSTOMER");
        long followUps = interactions.countByFollowUpDateIsNotNullAndStatusNotIn(
                EnumSet.of(InteractionStatus.RESOLVED, InteractionStatus.CLOSED));
        LocalDate today = LocalDate.now();
        long expiring = policies.countByStatusAndExpiryDateBetween(PolicyStatus.ACTIVE, today, today.plusDays(30));
        long overdue = interactions.countByFollowUpDateLessThanEqualAndStatusNotIn(today.minusDays(1),
                EnumSet.of(InteractionStatus.RESOLVED, InteractionStatus.CLOSED));
        String me = CurrentUser.username();
        var myClaims = claims.findTop5ByAssignedToUsernameAndStatusInOrderByCreatedAtAsc(me,
                EnumSet.of(ClaimStatus.SUBMITTED, ClaimStatus.UNDER_REVIEW, ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED))
                .stream().map(Mappers::claim).toList();
        var myFollowUps = interactions.findTop5ByAssignedToUsernameAndFollowUpDateLessThanEqualAndStatusNotInOrderByFollowUpDateAsc(
                me, today, EnumSet.of(InteractionStatus.RESOLVED, InteractionStatus.CLOSED))
                .stream().map(Mappers::interaction).toList();
        return new DashboardStats(customers.count(), policies.countByStatus(PolicyStatus.ACTIVE), pending,
                claimsByStatus.get("APPROVED"), open, interactionsByStatus.get("ESCALATED"), followUps,
                claims.findTop5ByOrderByCreatedAtDescIdDesc().stream().map(Mappers::claim).toList(),
                interactions.findTop5ByOrderByCreatedAtDescIdDesc().stream().map(Mappers::interaction).toList(),
                claimsByStatus, interactionsByStatus, expiring, overdue, myClaims, myFollowUps);
    }
}
