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
                   cwt.performed_by_user_id AS "performedByUserId",
                   cwt.merchant_account_id AS "customerWalletId",
                   cwa.customer_id AS "walletOwnerUserId",
                   cwa.currency AS "currency",
                   NULLIF(TRIM(CONCAT_WS(' ', wallet_owner.first_name, wallet_owner.last_name)), '')
                       AS "walletOwnerName",
                   NULLIF(TRIM(CONCAT_WS(' ', initiator.first_name, initiator.last_name)), '')
                       AS "performedByName",
                   cwt.staff_id AS "staffId",
                   NULLIF(TRIM(CONCAT_WS(' ', staff_user.first_name, staff_user.last_name)), '')
                       AS "staffName",
                   cwa.merchant_id AS "merchantId",
                   m.business_name AS "merchantName"
            FROM app.customer_wallet_transactions cwt
            JOIN app.customer_wallet_accounts cwa ON cwa.id = cwt.merchant_account_id
            JOIN app.merchants m ON m.id = cwa.merchant_id
            JOIN app.identity_users wallet_owner ON wallet_owner.id = cwa.customer_id
            JOIN app.identity_users initiator ON initiator.id = cwt.performed_by_user_id
            LEFT JOIN app.merchant_staff staff ON staff.id = cwt.staff_id
            LEFT JOIN app.identity_users staff_user ON staff_user.id = staff.user_id
            WHERE (cwa.customer_id = :customerUserId OR cwt.performed_by_user_id = :customerUserId)
              AND (CAST(:merchantId AS bigint) IS NULL OR cwa.merchant_id = :merchantId)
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
            WHERE (cwa.customer_id = :customerUserId OR cwt.performed_by_user_id = :customerUserId)
              AND (CAST(:merchantId AS bigint) IS NULL OR cwa.merchant_id = :merchantId)
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR cwt.transaction_type = :transactionType
                   OR cwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR cwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR cwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR cwt.created_at <= :toDate)
            """,
            nativeQuery = true)
    Page<CustomerHistoryRow> findHistory(@Param("customerUserId") Long customerUserId,
                                         @Param("merchantId") Long merchantId,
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

    Optional<CustomerWalletTransaction> findByTransactionNumberAndReferenceType(
            String transactionNumber, String referenceType);

    interface CustomerHistoryRow {

        String getTransactionNumber();

        String getTransactionType();

        String getReferenceType();

        BigDecimal getAmount();

        String getStatus();

        Instant getTransactionDate();

        String getDescription();

        String getTransactionReferenceNumber();

        Long getPerformedByUserId();

        Long getCustomerWalletId();

        Long getWalletOwnerUserId();

        String getWalletOwnerName();

        String getPerformedByName();

        String getCurrency();

        Long getStaffId();

        String getStaffName();

        Long getMerchantId();

        String getMerchantName();
    }
}
