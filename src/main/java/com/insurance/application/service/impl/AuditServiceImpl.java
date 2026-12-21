package com.insurance.application.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.insurance.application.entity.AuditLog;
import com.insurance.application.repository.AuditLogRepository;
import com.insurance.application.service.AuditService;
import com.insurance.application.util.CurrentUser;

@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository repository;

    public AuditServiceImpl(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void log(String action, String entityType, Object entityId, String details) {
        save(CurrentUser.username(), action, entityType, entityId == null ? null : String.valueOf(entityId), details);
    }

    @Override
    @Transactional
    public void logFor(String username, String action, String details) {
        save(username, action, null, null, details);
    }

    private void save(String username, String action, String entityType, String entityId, String details) {
        AuditLog entry = AuditLog.create();
        entry.setUsername(truncate(username == null ? "unknown" : username, 50));
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(truncate(details, 500));
        repository.save(entry);
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
