package com.insurance.application.service;

public interface AuditService {

    /** Records an action by the currently signed-in user. Never put customer personal data in {@code details}. */
    void log(String action, String entityType, Object entityId, String details);

    /** Records an action for an explicit username (login events happen before a security context exists). */
    void logFor(String username, String action, String details);
}
