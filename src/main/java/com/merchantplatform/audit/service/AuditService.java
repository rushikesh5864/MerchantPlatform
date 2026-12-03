package com.merchantplatform.audit.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.audit.entity.AuditLog;
import com.merchantplatform.audit.repository.AuditLogRepository;
import com.merchantplatform.common.util.RequestMetadata;

/**
 * Writes {@code audit_logs}. Entries never contain passwords, OTPs, tokens or full personal data:
 * callers pass identifiers and, where useful, the names of changed fields.
 */
@Service
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    /** Part of the caller's transaction: rolled back if the business operation fails. */
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(AuditEntry entry) {
        repository.save(toEntity(entry));
    }

    /** Own transaction: kept even when the caller then fails (e.g. a rejected login). */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependently(AuditEntry entry) {
        repository.save(toEntity(entry));
    }

    private static AuditLog toEntity(AuditEntry entry) {
        RequestMetadata request = RequestMetadata.current();
        return AuditLog.of(entry.userId(), entry.merchantId(), entry.action(), entry.entityType(), entry.entityId(),
                entry.oldValueJson(), entry.newValueJson(), request.ipAddress(), request.userAgent());
    }

    /**
     * @param userId       the acting user ({@code audit_logs.user_id} is NOT NULL)
     * @param newValueJson optional JSON text; must not contain sensitive values
     */
    public record AuditEntry(Long userId, Long merchantId, String action, String entityType, Long entityId,
                             String oldValueJson, String newValueJson) {

        public static AuditEntry of(Long userId, String action, String entityType, Long entityId) {
            return new AuditEntry(userId, null, action, entityType, entityId, null, null);
        }
    }
}
