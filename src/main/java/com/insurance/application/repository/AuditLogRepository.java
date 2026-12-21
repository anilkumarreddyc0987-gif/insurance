package com.insurance.application.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.insurance.application.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
