package com.merchantplatform.identity.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.merchantplatform.common.enums.RecordStatus;

/**
 * Maps {@code app.identity_permissions}. Reference data: seeded by script, read-only for the application.
 */
@Entity
@Table(name = "identity_permissions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdentityPermission {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "identity_permissions_seq")
    @SequenceGenerator(name = "identity_permissions_seq", sequenceName = "identity_permissions_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "code", nullable = false, length = 100)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Column(name = "module", nullable = false, length = 100)
    private String module;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RecordStatus status;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;
}
