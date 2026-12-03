package com.merchantplatform.identity.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Maps {@code app.identity_role_permissions}. Reference data: seeded by script, read-only for the application.
 */
@Entity
@Table(name = "identity_role_permissions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdentityRolePermission {

    @EmbeddedId
    private RolePermissionId id;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;
}
