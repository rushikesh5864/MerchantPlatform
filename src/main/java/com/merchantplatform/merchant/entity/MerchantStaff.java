package com.merchantplatform.merchant.entity;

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

import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.merchant.enums.StaffStatus;

/**
 * Maps {@code app.merchant_staff}: a person's role at one merchant. The owner has a row too
 * (role MERCHANT_OWNER), so every merchant access check is one lookup. Rows are never deleted.
 */
@Entity
@Table(name = "merchant_staff")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantStaff {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "merchant_staff_seq")
    @SequenceGenerator(name = "merchant_staff_seq", sequenceName = "merchant_staff_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private Long merchantId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** An {@code identity_roles.code}: MERCHANT_OWNER, MERCHANT_MANAGER or MERCHANT_CASHIER. */
    @Column(name = "role", nullable = false, length = 30)
    private String role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private StaffStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    public static MerchantStaff of(Long merchantId, Long userId, String role, StaffStatus status) {
        MerchantStaff staff = new MerchantStaff();
        staff.merchantId = merchantId;
        staff.userId = userId;
        staff.role = role;
        staff.status = status;
        return staff;
    }

    public boolean isOwner() {
        return RoleCodes.MERCHANT_OWNER.equals(role);
    }

    public boolean isActive() {
        return status == StaffStatus.ACTIVE;
    }
}
