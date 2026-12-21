package com.insurance.application.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.insurance.application.config.EligibilityProperties;
import com.insurance.application.dto.Views.RuleCheck;
import com.insurance.application.enums.EligibilityResult;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.enums.ServiceType;

/**
 * DEMONSTRATION eligibility rules. Pure logic with no database access so it is easy to unit test.
 * Overall result: any NOT_ELIGIBLE check wins, then any PENDING_REVIEW, otherwise ELIGIBLE.
 */
@Component
public class EligibilityEngine {

    /** Everything the rules need, gathered by the service. */
    public record Input(PolicyStatus policyStatus, LocalDate startDate, LocalDate expiryDate,
                        PaymentStatus paymentStatus, Set<ServiceType> coverage, Set<ServiceType> exclusions,
                        BigDecimal deductible, long openClaims, boolean vehicleOnPolicy,
                        ServiceType requestedService, LocalDate today) { }

    public record Evaluation(EligibilityResult result, List<RuleCheck> checks) { }

    private final EligibilityProperties properties;

    public EligibilityEngine(EligibilityProperties properties) {
        this.properties = properties;
    }

    public Evaluation evaluate(Input in) {
        List<RuleCheck> checks = new ArrayList<>();

        checks.add(in.vehicleOnPolicy()
                ? pass("Vehicle on policy", "The vehicle is listed on this policy.")
                : fail("Vehicle on policy", "The vehicle is not listed on this policy."));

        checks.add(in.policyStatus() == PolicyStatus.ACTIVE
                ? pass("Policy status", "The policy is active.")
                : fail("Policy status", "The policy status is " + in.policyStatus() + ", so services are not available."));

        if (in.today().isBefore(in.startDate())) {
            checks.add(fail("Policy dates", "The policy has not started yet (starts " + in.startDate() + ")."));
        } else if (in.today().isAfter(in.expiryDate())) {
            checks.add(fail("Policy dates", "The policy expired on " + in.expiryDate() + "."));
        } else {
            long daysLeft = ChronoUnit.DAYS.between(in.today(), in.expiryDate());
            checks.add(daysLeft <= properties.expiryWarningDays()
                    ? review("Policy dates", "The policy expires in " + daysLeft + " day(s); confirm renewal before proceeding.")
                    : pass("Policy dates", "The policy is in force until " + in.expiryDate() + "."));
        }

        checks.add(switch (in.paymentStatus()) {
            case PAID -> pass("Premium payment", "The premium is paid.");
            case PENDING -> review("Premium payment", "Premium payment is pending confirmation.");
            case OVERDUE -> fail("Premium payment", "The premium payment is overdue.");
        });

        ServiceType service = in.requestedService();
        if (in.exclusions().contains(service)) {
            checks.add(fail("Exclusions", service + " is listed as an exclusion on this policy."));
        } else {
            checks.add(pass("Exclusions", service + " is not excluded."));
        }
        checks.add(in.coverage().contains(service)
                ? pass("Coverage", service + " is included in the policy coverage.")
                : fail("Coverage", service + " is not included in the policy coverage."));

        checks.add(in.openClaims() >= properties.maxOpenClaims()
                ? review("Existing claims", in.openClaims() + " open claim(s) on this policy; a supervisor should review.")
                : pass("Existing claims", in.openClaims() + " open claim(s) on this policy."));

        checks.add(pass("Deductible", "A deductible of " + in.deductible() + " applies to any claim (information only)."));

        EligibilityResult overall = EligibilityResult.ELIGIBLE;
        for (RuleCheck check : checks) {
            if (check.result() == EligibilityResult.NOT_ELIGIBLE) {
                overall = EligibilityResult.NOT_ELIGIBLE;
                break;
            }
            if (check.result() == EligibilityResult.PENDING_REVIEW) {
                overall = EligibilityResult.PENDING_REVIEW;
            }
        }
        return new Evaluation(overall, checks);
    }

    private static RuleCheck pass(String rule, String text) {
        return new RuleCheck(rule, EligibilityResult.ELIGIBLE, text);
    }

    private static RuleCheck fail(String rule, String text) {
        return new RuleCheck(rule, EligibilityResult.NOT_ELIGIBLE, text);
    }

    private static RuleCheck review(String rule, String text) {
        return new RuleCheck(rule, EligibilityResult.PENDING_REVIEW, text);
    }
}
