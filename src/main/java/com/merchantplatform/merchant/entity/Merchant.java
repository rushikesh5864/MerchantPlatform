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

import com.merchantplatform.merchant.enums.MerchantStatus;

/**
 * Maps {@code app.merchants}. Category and owner are referenced by id to keep modules decoupled.
 */
@Entity
@Table(name = "merchants")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Merchant {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "merchants_seq")
    @SequenceGenerator(name = "merchants_seq", sequenceName = "merchants_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(name = "owner_user_id", nullable = false, updatable = false)
    private Long ownerUserId;

    @Column(name = "business_name", nullable = false, length = 200)
    private String businessName;

    @Column(name = "business_description", columnDefinition = "text")
    private String businessDescription;

    /** Business contact number (may differ from the owner's login mobile). */
    @Column(name = "mobile_number", nullable = false, length = 20)
    private String mobileNumber;

    @Column(name = "email", length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private MerchantStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    @Column(name = "merchant_code", nullable = false, updatable = false, length = 20)
    private String merchantCode;

    @Column(name = "qr_code_path", length = 500)
    private String qrCodePath;

    @Column(name = "review_rating_link", length = 20000)
    private String reviewRatingLink;

    public static Merchant register(Long ownerUserId, Long categoryId, String businessName, String businessDescription,
                                    String mobileNumber, String email, String merchantCode, String reviewRatingLink) {
        Merchant merchant = new Merchant();
        merchant.ownerUserId = ownerUserId;
        merchant.categoryId = categoryId;
        merchant.businessName = businessName;
        merchant.businessDescription = businessDescription;
        merchant.mobileNumber = mobileNumber;
        merchant.email = email;
        merchant.merchantCode = merchantCode;
        merchant.status = MerchantStatus.PENDING;
        merchant.reviewRatingLink = reviewRatingLink;
        return merchant;
    }

    public boolean isActive() {
        return status == MerchantStatus.ACTIVE;
    }
}
