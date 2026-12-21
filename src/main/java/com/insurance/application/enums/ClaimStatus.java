package com.insurance.application.enums;

import java.util.EnumSet;
import java.util.Set;

/** Claim lifecycle. The allowed transitions are the single source of truth for status changes. */
public enum ClaimStatus {
    SUBMITTED, UNDER_REVIEW, ADDITIONAL_INFORMATION_REQUIRED, APPROVED, REJECTED, SETTLED, CANCELLED;

    public Set<ClaimStatus> allowedNext() {
        return switch (this) {
            case SUBMITTED -> EnumSet.of(UNDER_REVIEW, CANCELLED);
            case UNDER_REVIEW -> EnumSet.of(ADDITIONAL_INFORMATION_REQUIRED, APPROVED, REJECTED, CANCELLED);
            case ADDITIONAL_INFORMATION_REQUIRED -> EnumSet.of(UNDER_REVIEW, CANCELLED);
            case APPROVED -> EnumSet.of(SETTLED);
            case REJECTED, SETTLED, CANCELLED -> EnumSet.noneOf(ClaimStatus.class);
        };
    }

    public boolean canMoveTo(ClaimStatus target) {
        return allowedNext().contains(target);
    }

    /** Approving or rejecting needs a supervisor or administrator. */
    public boolean isDecision() {
        return this == APPROVED || this == REJECTED;
    }

    public boolean isTerminal() {
        return allowedNext().isEmpty();
    }
}
