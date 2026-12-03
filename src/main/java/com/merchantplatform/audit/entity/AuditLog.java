package com.merchantplatform.audit.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

/**
 * Maps {@code app.audit_logs}. Insert-only.
 * <p>
 * {@code old_value}/{@code new_value} (jsonb) and {@code ip_address} (inet) are held as text and cast by
 * PostgreSQL on insert, so no JSON library or custom type is involved in persistence.
 */
@Entity
@Immutable
@Table(name = "audit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_logs_seq")
    @SequenceGenerator(name = "audit_logs_seq", sequenceName = "audit_logs_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "merchant_id")
    private Long merchantId;

    @Column(name = "action", nullable = false, length = 100)
    private String action;

    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;

    @Column(name = "entity_id")
    private Long entityId;

    @ColumnTransformer(write = "?::jsonb")
    @Column(name = "old_value", columnDefinition = "jsonb")
    private String oldValue;

    @ColumnTransformer(write = "?::jsonb")
    @Column(name = "new_value", columnDefinition = "jsonb")
    private String newValue;

    @ColumnTransformer(write = "?::inet")
    @Column(name = "ip_address", columnDefinition = "inet")
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "text")
    private String userAgent;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public static AuditLog of(Long userId, Long merchantId, String action, String entityType, Long entityId,
                              String oldValueJson, String newValueJson, String ipAddress, String userAgent) {
        AuditLog log = new AuditLog();
        log.userId = userId;
        log.merchantId = merchantId;
        log.action = action;
        log.entityType = entityType;
        log.entityId = entityId;
        log.oldValue = oldValueJson;
        log.newValue = newValueJson;
        log.ipAddress = ipAddress;
        log.userAgent = userAgent;
        return log;
    }
}
