package com.merchantplatform.identity.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;

/**
 * Maps {@code app.identity_user_roles}: a global role granted to a user.
 */
@Entity
@Table(name = "identity_user_roles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdentityUserRole {

    @EmbeddedId
    private UserRoleId id;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public IdentityUserRole(Long userId, Long roleId) {
        this.id = new UserRoleId(userId, roleId);
    }
}
