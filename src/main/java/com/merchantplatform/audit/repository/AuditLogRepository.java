package com.merchantplatform.audit.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.audit.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
