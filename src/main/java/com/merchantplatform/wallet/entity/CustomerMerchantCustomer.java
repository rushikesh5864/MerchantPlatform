package com.merchantplatform.wallet.entity;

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

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Maps the merchant association for an identity user. {@code userId} references identity_users.id.
 */
@Entity
@Table(name = "customer_merchant_customers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerMerchantCustomer {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customer_merchant_customers_seq")
    @SequenceGenerator(name = "customer_merchant_customers_seq",
            sequenceName = "customer_merchant_customers_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private Long merchantId;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "joined_at", columnDefinition = "timestamptz")
    private Instant joinedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;
}
