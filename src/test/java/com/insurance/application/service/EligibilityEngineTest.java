package com.insurance.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.insurance.application.config.EligibilityProperties;
import com.insurance.application.dto.Views.RuleCheck;
import com.insurance.application.enums.EligibilityResult;
import com.insurance.application.enums.PaymentStatus;
import com.insurance.application.enums.PolicyStatus;
import com.insurance.application.enums.ServiceType;
import com.insurance.application.service.impl.EligibilityEngine;
import com.insurance.application.service.impl.EligibilityEngine.Evaluation;
import com.insurance.application.service.impl.EligibilityEngine.Input;

/** The demonstration eligibility rules, tested without Spring or a database. */
class EligibilityEngineTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    private final EligibilityEngine engine = new EligibilityEngine(new EligibilityProperties(2, 30));

    private Input input(PolicyStatus status, LocalDate start, LocalDate expiry, PaymentStatus payment,
                        Set<ServiceType> coverage, Set<ServiceType> exclusions, long openClaims, boolean onPolicy,
                        ServiceType service) {
        return new Input(status, start, expiry, payment, coverage, exclusions, new BigDecimal("250.00"),
                openClaims, onPolicy, service, TODAY);
    }

    /** A policy that passes every rule for TOWING; each test changes one thing. */
    private Input towing(PolicyStatus status, LocalDate start, LocalDate expiry, PaymentStatus payment,
                         long openClaims, boolean onPolicy) {
        return input(status, start, expiry, payment, EnumSet.of(ServiceType.TOWING, ServiceType.THEFT),
                EnumSet.noneOf(ServiceType.class), openClaims, onPolicy, ServiceType.TOWING);
    }

    private Input healthy() {
        return towing(PolicyStatus.ACTIVE, TODAY.minusDays(100), TODAY.plusDays(200), PaymentStatus.PAID, 0, true);
    }

    @Test
    @DisplayName("A healthy active, paid, covered policy is eligible")
    void eligibleWhenAllRulesPass() {
        Evaluation result = engine.evaluate(healthy());
        assertThat(result.result()).isEqualTo(EligibilityResult.ELIGIBLE);
        assertThat(result.checks()).isNotEmpty();
    }

    @Test
    @DisplayName("A cancelled policy is not eligible and says why")
    void cancelledPolicyIsNotEligible() {
        Evaluation result = engine.evaluate(
                towing(PolicyStatus.CANCELLED, TODAY.minusDays(100), TODAY.plusDays(200), PaymentStatus.PAID, 0, true));
        assertThat(result.result()).isEqualTo(EligibilityResult.NOT_ELIGIBLE);
        assertThat(explanationFor(result, "Policy status")).contains("CANCELLED");
    }

    @Test
    @DisplayName("An expired policy date is not eligible")
    void expiredDateIsNotEligible() {
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.minusDays(400), TODAY.minusDays(1), PaymentStatus.PAID, 0, true)).result())
                .isEqualTo(EligibilityResult.NOT_ELIGIBLE);
    }

    @Test
    @DisplayName("A policy that has not started yet is not eligible")
    void futureStartIsNotEligible() {
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.plusDays(2), TODAY.plusDays(365), PaymentStatus.PAID, 0, true)).result())
                .isEqualTo(EligibilityResult.NOT_ELIGIBLE);
    }

    @Test
    @DisplayName("Overdue premium is not eligible; pending premium needs review")
    void paymentRules() {
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.OVERDUE, 0, true)).result())
                .isEqualTo(EligibilityResult.NOT_ELIGIBLE);
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PENDING, 0, true)).result())
                .isEqualTo(EligibilityResult.PENDING_REVIEW);
    }

    @Test
    @DisplayName("A service outside the coverage is not eligible")
    void notCovered() {
        Input in = input(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PAID,
                EnumSet.of(ServiceType.TOWING), EnumSet.noneOf(ServiceType.class), 0, true, ServiceType.THEFT);
        Evaluation result = engine.evaluate(in);
        assertThat(result.result()).isEqualTo(EligibilityResult.NOT_ELIGIBLE);
        assertThat(explanationFor(result, "Coverage")).contains("not included");
    }

    @Test
    @DisplayName("An exclusion overrides coverage")
    void exclusionWins() {
        Input in = input(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PAID,
                EnumSet.of(ServiceType.WINDSCREEN), EnumSet.of(ServiceType.WINDSCREEN), 0, true, ServiceType.WINDSCREEN);
        assertThat(engine.evaluate(in).result()).isEqualTo(EligibilityResult.NOT_ELIGIBLE);
    }

    @Test
    @DisplayName("A vehicle not on the policy is not eligible")
    void vehicleMustBeOnPolicy() {
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PAID, 0, false)).result())
                .isEqualTo(EligibilityResult.NOT_ELIGIBLE);
    }

    @Test
    @DisplayName("Too many open claims, or a policy expiring soon, needs review")
    void reviewRules() {
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PAID, 2, true)).result())
                .isEqualTo(EligibilityResult.PENDING_REVIEW);
        assertThat(engine.evaluate(
                towing(PolicyStatus.ACTIVE, TODAY.minusDays(300), TODAY.plusDays(10), PaymentStatus.PAID, 0, true)).result())
                .isEqualTo(EligibilityResult.PENDING_REVIEW);
    }

    @Test
    @DisplayName("NOT_ELIGIBLE wins over PENDING_REVIEW")
    void failureBeatsReview() {
        assertThat(engine.evaluate(
                towing(PolicyStatus.EXPIRED, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PENDING, 5, true)).result())
                .isEqualTo(EligibilityResult.NOT_ELIGIBLE);
    }

    @Test
    @DisplayName("Thresholds are configurable")
    void thresholdsAreConfigurable() {
        EligibilityEngine strict = new EligibilityEngine(new EligibilityProperties(1, 30));
        Input in = towing(PolicyStatus.ACTIVE, TODAY.minusDays(10), TODAY.plusDays(300), PaymentStatus.PAID, 1, true);
        assertThat(engine.evaluate(in).result()).isEqualTo(EligibilityResult.ELIGIBLE);
        assertThat(strict.evaluate(in).result()).isEqualTo(EligibilityResult.PENDING_REVIEW);
    }

    private static String explanationFor(Evaluation evaluation, String rule) {
        return evaluation.checks().stream().filter(c -> c.rule().equals(rule)).map(RuleCheck::explanation).findFirst().orElse("");
    }
}
