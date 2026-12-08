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
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;

/**
 * Maps {@code app.identity_users}. Column names, lengths and nullability follow the frozen schema.
 */
@Entity
@Table(name = "identity_users")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdentityUser {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "identity_users_seq")
    @SequenceGenerator(name = "identity_users_seq", sequenceName = "identity_users_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "mobile_number", nullable = false, length = 20)
    private String mobileNumber;

    @Column(name = "email", length = 255)
    private String email;

    /** BCrypt hash; never the password or PIN itself. NULL only for accounts awaiting credentials. */
    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    /** Relative path under the configured profile-photo storage directory. */
    @Column(name = "profile_image_url", columnDefinition = "text")
    private String profileImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private UserStatus status;

    @Column(name = "last_login_at", columnDefinition = "timestamptz")
    private Instant lastLoginAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 30)
    private UserType type;

    public static IdentityUser create(String mobileNumber, String firstName, String lastName, String email,
                                      String passwordHash, UserType type, UserStatus status) {
        IdentityUser user = new IdentityUser();
        user.mobileNumber = mobileNumber;
        user.firstName = firstName;
        user.lastName = lastName;
        user.email = email;
        user.passwordHash = passwordHash;
        user.type = type;
        user.status = status;
        return user;
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    /** Display name: first name plus last name when present. */
    public String fullName() {
        return lastName == null || lastName.isBlank() ? firstName : firstName + " " + lastName;
    }
}
