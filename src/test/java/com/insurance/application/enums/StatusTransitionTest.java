package com.insurance.application.enums;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class StatusTransitionTest {

    @Test
    @DisplayName("Claim workflow allows the expected forward moves")
    void claimForwardMoves() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.UNDER_REVIEW)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.APPROVED)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.REJECTED)).isTrue();
        assertThat(ClaimStatus.UNDER_REVIEW.canMoveTo(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED)).isTrue();
        assertThat(ClaimStatus.ADDITIONAL_INFORMATION_REQUIRED.canMoveTo(ClaimStatus.UNDER_REVIEW)).isTrue();
        assertThat(ClaimStatus.APPROVED.canMoveTo(ClaimStatus.SETTLED)).isTrue();
    }

    @Test
    @DisplayName("Claims cannot skip review or move backwards")
    void claimIllegalMoves() {
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.APPROVED)).isFalse();
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.SETTLED)).isFalse();
        assertThat(ClaimStatus.APPROVED.canMoveTo(ClaimStatus.UNDER_REVIEW)).isFalse();
        assertThat(ClaimStatus.SUBMITTED.canMoveTo(ClaimStatus.SUBMITTED)).isFalse();
    }

    @Test
    @DisplayName("Rejected, settled and cancelled claims are final")
    void claimTerminalStates() {
        for (ClaimStatus s : new ClaimStatus[] {ClaimStatus.REJECTED, ClaimStatus.SETTLED, ClaimStatus.CANCELLED}) {
            assertThat(s.isTerminal()).isTrue();
            for (ClaimStatus target : ClaimStatus.values()) {
                assertThat(s.canMoveTo(target)).isFalse();
            }
        }
    }

    @Test
    @DisplayName("Only approve and reject are decisions")
    void decisions() {
        for (ClaimStatus s : ClaimStatus.values()) {
            assertThat(s.isDecision()).isEqualTo(s == ClaimStatus.APPROVED || s == ClaimStatus.REJECTED);
        }
    }

    @Test
    @DisplayName("Interactions can move freely except out of CLOSED")
    void interactionTransitions() {
        assertThat(InteractionStatus.OPEN.canMoveTo(InteractionStatus.ESCALATED)).isTrue();
        assertThat(InteractionStatus.RESOLVED.canMoveTo(InteractionStatus.OPEN)).isTrue();
        assertThat(InteractionStatus.OPEN.canMoveTo(InteractionStatus.OPEN)).isFalse();
        for (InteractionStatus target : InteractionStatus.values()) {
            assertThat(InteractionStatus.CLOSED.canMoveTo(target)).isFalse();
        }
        assertThat(InteractionStatus.RESOLVED.requiresResolution()).isTrue();
        assertThat(InteractionStatus.IN_PROGRESS.requiresResolution()).isFalse();
    }
}
