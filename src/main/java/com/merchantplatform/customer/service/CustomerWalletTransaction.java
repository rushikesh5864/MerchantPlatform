package com.merchantplatform.customer.service;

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
@Table(name = "customer_wallet_transactions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerWalletTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customer_wallet_transactions_seq")
    @SequenceGenerator(name = "customer_wallet_transactions_seq",
            sequenceName = "wallet_transactions_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "merchant_account_id", nullable = false, updatable = false)
    private Long merchantAccountId;

    @Column(name = "transaction_number", nullable = false, updatable = false, length = 100)
    private String transactionNumber;

    @Column(name = "transaction_type", nullable = false, updatable = false, length = 50)
    private String transactionType;

    @Column(name = "status", nullable = false, updatable = false, length = 30)
    private String status;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal amount;

    @Column(name = "idempotency_key", updatable = false)
    private UUID idempotencyKey;

    @Column(name = "balance_before", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal balanceAfter;

    @Column(name = "performed_by_user_id", nullable = false, updatable = false)
    private Long performedByUserId;

    @Column(name = "staff_id", updatable = false)
    private Long staffId;

    @Column(name = "reference_type", length = 50, updatable = false)
    private String referenceType;

    @Column(name = "reference_id", updatable = false)
    private Long referenceId;

    @Column(name = "transaction_reference_number", length = 100, updatable = false)
    private String transactionReferenceNumber;

    @Column(name = "expires_at", columnDefinition = "timestamptz", updatable = false)
    private Instant expiresAt;

    @Column(name = "description", columnDefinition = "text", updatable = false)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public static CustomerWalletTransaction credit(Long walletId, String transactionNumber, BigDecimal amount,
                                                   BigDecimal balanceBefore, BigDecimal balanceAfter, Long actorId,
                                                   UUID idempotencyKey, Instant createdAt, Instant expiresAt) {
        CustomerWalletTransaction transaction = new CustomerWalletTransaction();
        transaction.merchantAccountId = walletId;
        transaction.transactionNumber = transactionNumber;
        transaction.transactionType = "CREDIT";
        transaction.status = "SUCCESS";
        transaction.amount = amount;
        transaction.idempotencyKey = idempotencyKey;
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.performedByUserId = actorId;
        transaction.referenceType = "CUSTOMER_WALLET_TOP_UP";
        transaction.referenceId = walletId;
        transaction.description = "Merchant top-up";
        transaction.createdAt = createdAt;
        transaction.expiresAt = expiresAt;
        return transaction;
    }

    public static CustomerWalletTransaction promotionalCredit(Long walletId,
                                                               BigDecimal amount, BigDecimal balanceBefore,
                                                               BigDecimal balanceAfter, Long actorId,
                                                               String transactionReferenceNumber,
                                                               Instant createdAt, Instant expiresAt, UUID idempotencyKey) {
        CustomerWalletTransaction transaction = credit(walletId, transactionReferenceNumber, amount, balanceBefore,
                balanceAfter, actorId, null, createdAt, null);
        transaction.transactionType = "CREDIT";
        transaction.referenceType = "CUSTOMER_WALLET_PROMOTIONAL_BONUS";
        transaction.transactionReferenceNumber = transactionReferenceNumber;
        transaction.expiresAt = expiresAt;
        transaction.idempotencyKey = idempotencyKey;
        transaction.description = "Merchant promotional bonus";
        return transaction;
    }

    public static CustomerWalletTransaction debit(Long walletId, String transactionNumber, BigDecimal amount,
                                                  BigDecimal balanceBefore, BigDecimal balanceAfter, Long actorId,
                                                  Long merchantId, Long staffId, UUID idempotencyKey) {
        CustomerWalletTransaction transaction = new CustomerWalletTransaction();
        transaction.merchantAccountId = walletId;
        transaction.transactionNumber = transactionNumber;
        transaction.transactionType = "DEBIT";
        transaction.status = "SUCCESS";
        transaction.amount = amount;
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.performedByUserId = actorId;
        transaction.staffId = staffId;
        transaction.referenceType = "CUSTOMER_MERCHANT_TRANSFER";
        transaction.referenceId = merchantId;
        transaction.description = "Customer wallet transfer to merchant";
        transaction.idempotencyKey = idempotencyKey;
        transaction.createdAt = Instant.now();
        return transaction;
    }

    public static CustomerWalletTransaction registeredGuestCredit(
            Long walletId, String transactionNumber, BigDecimal amount, BigDecimal balanceBefore,
            BigDecimal balanceAfter, Long actorId, Long merchantId, Long staffId, Instant createdAt) {
        CustomerWalletTransaction transaction = new CustomerWalletTransaction();
        transaction.merchantAccountId = walletId;
        transaction.transactionNumber = transactionNumber;
        transaction.transactionType = "CREDIT";
        transaction.status = "SUCCESS";
        transaction.amount = amount;
        transaction.balanceBefore = balanceBefore;
        transaction.balanceAfter = balanceAfter;
        transaction.performedByUserId = actorId;
        transaction.staffId = staffId;
        transaction.referenceType = "CUSTOMER_GUEST_CHECKOUT";
        transaction.referenceId = merchantId;
        transaction.description = "External payment credited to customer wallet";
        transaction.createdAt = createdAt;
        return transaction;
    }

    public static CustomerWalletTransaction registeredGuestDebit(
            Long walletId, String transactionNumber, BigDecimal amount, BigDecimal balanceBefore,
            BigDecimal balanceAfter, Long actorId, Long merchantId, Long staffId,
            UUID idempotencyKey, Instant createdAt) {
        CustomerWalletTransaction transaction = registeredGuestCredit(
                walletId, transactionNumber, amount, balanceBefore, balanceAfter, actorId,
                merchantId, staffId, createdAt);
        transaction.transactionType = "DEBIT";
        transaction.idempotencyKey = idempotencyKey;
        transaction.description = "Registered customer guest checkout";
        return transaction;
    }
}
