package com.merchantplatform.merchant.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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

@Entity
@Table(name = "merchant_wallet_transactions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantWalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "merchant_wallet_transactions_seq")
    @SequenceGenerator(name = "merchant_wallet_transactions_seq",
            sequenceName = "merchant_wallet_transactions_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "merchant_wallet_id", nullable = false, updatable = false)
    private Long merchantWalletId;

    @Column(name = "transaction_number", nullable = false, updatable = false, length = 100)
    private String transactionNumber;

    @Column(name = "transaction_type", nullable = false, updatable = false, length = 50)
    private String transactionType;

    @Column(name = "status", nullable = false, updatable = false, length = 30)
    private String status;

    @Column(name = "payment_method", nullable = false, updatable = false, length = 30)
    private String paymentMethod;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal amount;

    @Column(name = "idempotency_key", updatable = false)
    private UUID idempotencyKey;

    @Column(name = "reference_type", length = 50, updatable = false)
    private String referenceType;

    @Column(name = "reference_id", updatable = false)
    private Long referenceId;

    @Column(name = "transaction_reference_number", length = 100, updatable = false)
    private String transactionReferenceNumber;

    @Column(name = "expires_at", columnDefinition = "timestamptz", updatable = false)
    private Instant expiresAt;

    @Column(name = "performed_by_user_id", nullable = false, updatable = false)
    private Long performedByUserId;

    @Column(name = "staff_id", updatable = false)
    private Long staffId;

    @Column(name = "description", columnDefinition = "text", updatable = false)
    private String description;

    @Column(name = "balance_before", precision = 19, scale = 4, updatable = false)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after", precision = 19, scale = 4, updatable = false)
    private BigDecimal balanceAfter;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public static MerchantWalletTransaction credit(Long walletId, String transactionNumber, String paymentMethod,
                                                    BigDecimal amount, BigDecimal balanceBefore,
                                                    BigDecimal balanceAfter, Long actorId, Long referenceId,
                                                    UUID idempotencyKey, Instant createdAt, Instant expiresAt) {
        MerchantWalletTransaction transaction = new MerchantWalletTransaction();
        transaction.merchantWalletId = walletId;
        transaction.transactionNumber = transactionNumber;
        transaction.transactionType = "CREDIT";
        transaction.status = "SUCCESS";
        transaction.paymentMethod = paymentMethod;
        transaction.amount = amount;
        transaction.idempotencyKey = idempotencyKey;
        transaction.referenceType = "CUSTOMER_WALLET_TOP_UP";
        transaction.referenceId = referenceId;
        transaction.performedByUserId = actorId;
        transaction.description = "Customer wallet top-up";
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.createdAt = createdAt;
        transaction.expiresAt = expiresAt;
        return transaction;
    }

    public static MerchantWalletTransaction promotionalCredit(Long walletId,
                                                               String paymentMethod, BigDecimal amount,
                                                               BigDecimal balanceBefore, BigDecimal balanceAfter,
                                                               Long actorId, Long customerWalletId,
                                                               String transactionReferenceNumber,
                                                               Instant createdAt, Instant expiresAt, UUID idempotencyKey) {
        MerchantWalletTransaction transaction = credit(walletId, transactionReferenceNumber, paymentMethod, amount,
                balanceBefore, balanceAfter, actorId, customerWalletId, null, createdAt, null);
        transaction.transactionType = "CREDIT";
        transaction.referenceType = "CUSTOMER_WALLET_PROMOTIONAL_BONUS";
        transaction.transactionReferenceNumber = transactionReferenceNumber;
        transaction.expiresAt = expiresAt;
        transaction.description = "Customer wallet promotional bonus";
        transaction.idempotencyKey = idempotencyKey;
        return transaction;
    }

    public static MerchantWalletTransaction customerTransferCredit(Long walletId, String transactionNumber,
                                                                    BigDecimal amount, BigDecimal balanceBefore,
                                                                    BigDecimal balanceAfter, Long actorId,
                                                                    Long customerWalletId, Long staffId,
                                                                    UUID idempotencyKey) {
        MerchantWalletTransaction transaction = new MerchantWalletTransaction();
        transaction.merchantWalletId = walletId;
        transaction.transactionNumber = transactionNumber;
        transaction.transactionType = "CREDIT";
        transaction.status = "SUCCESS";
        transaction.paymentMethod = "WALLET";
        transaction.amount = amount;
        transaction.idempotencyKey = idempotencyKey;
        transaction.referenceType = "CUSTOMER_MERCHANT_TRANSFER";
        transaction.referenceId = customerWalletId;
        transaction.performedByUserId = actorId;
        transaction.staffId = staffId;
        transaction.description = "Customer wallet transfer";
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.createdAt = Instant.now();
        return transaction;
    }

    public static MerchantWalletTransaction guestCheckout(Long walletId, String transactionNumber,
                                                           String paymentMethod, BigDecimal amount,
                                                           BigDecimal balanceBefore, BigDecimal balanceAfter,
                                                           Long actorId, Long staffId, UUID idempotencyKey,
                                                           String description, Instant createdAt) {
        MerchantWalletTransaction transaction = new MerchantWalletTransaction();
        transaction.merchantWalletId = walletId;
        transaction.transactionNumber = transactionNumber;
        transaction.transactionType = "CREDIT";
        transaction.status = "SUCCESS";
        transaction.paymentMethod = paymentMethod;
        transaction.amount = amount;
        transaction.idempotencyKey = idempotencyKey;
        transaction.referenceType = "GUEST_CHECKOUT";
        transaction.performedByUserId = actorId;
        transaction.staffId = staffId;
        transaction.description = description;
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.createdAt = createdAt;
        return transaction;
    }

    public static MerchantWalletTransaction registeredGuestCheckout(
            Long walletId, String transactionNumber, String paymentMethod, BigDecimal amount,
            BigDecimal balanceBefore, BigDecimal balanceAfter, Long actorId, Long staffId,
            Long customerWalletId, UUID idempotencyKey, String description, Instant createdAt) {
        MerchantWalletTransaction transaction = guestCheckout(
                walletId, transactionNumber, paymentMethod, amount, balanceBefore, balanceAfter,
                actorId, staffId, idempotencyKey, description, createdAt);
        transaction.referenceType = "CUSTOMER_GUEST_CHECKOUT";
        transaction.referenceId = customerWalletId;
        return transaction;
    }
}
