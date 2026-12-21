package com.insurance.application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurable DEMONSTRATION eligibility rules (see application.properties, prefix app.eligibility).
 * These are not any real insurer's underwriting policy.
 *
 * @param maxOpenClaims         open claims on a policy at or above this number send the check to review
 * @param expiryWarningDays     a policy expiring within this many days is sent to review
 */
@ConfigurationProperties(prefix = "app.eligibility")
public record EligibilityProperties(int maxOpenClaims, int expiryWarningDays) {

    public EligibilityProperties {
        if (maxOpenClaims <= 0) {
            maxOpenClaims = 2;
        }
        if (expiryWarningDays < 0) {
            expiryWarningDays = 30;
        }
    }
}
