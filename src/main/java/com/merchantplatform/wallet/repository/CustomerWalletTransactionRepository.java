package com.merchantplatform.wallet.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.customer.service.CustomerWalletTransaction;

public interface CustomerWalletTransactionRepository extends JpaRepository<CustomerWalletTransaction, Long> {

    @Query(value = """
            SELECT cwt.transaction_number AS "transactionNumber",
                   cwt.transaction_type AS "transactionType",
                   cwt.reference_type AS "referenceType",
                   cwt.amount AS "amount",
                   cwt.status AS "status",
                   cwt.created_at AS "transactionDate",
                   cwt.description AS "description",
                   cwt.transaction_reference_number AS "transactionReferenceNumber",
                   cwa.merchant_id AS "merchantId",
                   m.business_name AS "merchantName"
            FROM app.customer_wallet_transactions cwt
            JOIN app.customer_wallet_accounts cwa ON cwa.id = cwt.merchant_account_id
            JOIN app.merchants m ON m.id = cwa.merchant_id
            WHERE cwa.customer_id = :customerUserId
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR cwt.transaction_type = :transactionType
                   OR cwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR cwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR cwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR cwt.created_at <= :toDate)
            ORDER BY cwt.created_at DESC, cwt.id DESC
            """,
            countQuery = """
            SELECT count(*)
            FROM app.customer_wallet_transactions cwt
            JOIN app.customer_wallet_accounts cwa ON cwa.id = cwt.merchant_account_id
            WHERE cwa.customer_id = :customerUserId
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR cwt.transaction_type = :transactionType
                   OR cwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR cwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR cwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR cwt.created_at <= :toDate)
            """,
            nativeQuery = true)
    Page<CustomerHistoryRow> findHistory(@Param("customerUserId") Long customerUserId,
                                         @Param("transactionType") String transactionType,
                                         @Param("status") String status,
                                         @Param("fromDate") Instant fromDate,
                                         @Param("toDate") Instant toDate,
                                         Pageable pageable);

    Optional<CustomerWalletTransaction> findByPerformedByUserIdAndIdempotencyKey(Long performedByUserId,
                                                                                 UUID idempotencyKey);

    Optional<CustomerWalletTransaction> findByTransactionReferenceNumberAndReferenceType(
            String transactionReferenceNumber, String referenceType);

    Optional<CustomerWalletTransaction> findByTransactionNumberAndPerformedByUserId(String transactionNumber,
                                                                                     Long performedByUserId);

    interface CustomerHistoryRow {

        String getTransactionNumber();

        String getTransactionType();

        String getReferenceType();

        BigDecimal getAmount();

        String getStatus();

        Instant getTransactionDate();

        String getDescription();

        String getTransactionReferenceNumber();

        Long getMerchantId();

        String getMerchantName();
    }
}
