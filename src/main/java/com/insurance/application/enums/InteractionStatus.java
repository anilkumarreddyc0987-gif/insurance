package com.insurance.application.enums;

public enum InteractionStatus {
    OPEN, IN_PROGRESS, WAITING_FOR_CUSTOMER, ESCALATED, RESOLVED, CLOSED;

    /** A closed interaction is final; every other status may move to any other status. */
    public boolean canMoveTo(InteractionStatus target) {
        return this != CLOSED && this != target;
    }

    public boolean requiresResolution() {
        return this == RESOLVED || this == CLOSED;
    }

    public boolean isFinished() {
        return this == RESOLVED || this == CLOSED;
    }
}
