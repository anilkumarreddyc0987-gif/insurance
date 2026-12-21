package com.insurance.application.security;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import com.insurance.application.service.AuditService;

/** Writes login success and failure to audit_logs. Passwords are never read or recorded. */
@Component
public class AuthenticationAuditListener {

    private final AuditService auditService;

    public AuthenticationAuditListener(AuditService auditService) {
        this.auditService = auditService;
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        auditService.logFor(event.getAuthentication().getName(), "LOGIN_SUCCESS", null);
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        auditService.logFor(String.valueOf(event.getAuthentication().getName()), "LOGIN_FAILURE",
                event.getException().getClass().getSimpleName());
    }
}
