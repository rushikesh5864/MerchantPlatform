package com.merchantplatform.wallet.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.merchant.service.MerchantWalletTransaction;

public interface MerchantWalletTransactionRepository extends JpaRepository<MerchantWalletTransaction, Long> {

    @Query(value = """
            SELECT mwt.transaction_number AS "transactionNumber",
                   mwt.transaction_type AS "transactionType",
                   mwt.reference_type AS "referenceType",
                   mwt.amount AS "amount",
                   mwt.status AS "status",
                   mwt.created_at AS "transactionDate",
                   mwt.description AS "description",
                   mwt.transaction_reference_number AS "transactionReferenceNumber",
                   mwt.payment_method AS "paymentMethod",
                   customer.user_id AS "customerUserId",
                   customer.name AS "customerName",
                   customer_user.mobile_number AS "customerMobileNumber"
            FROM app.merchant_wallet_transactions mwt
            JOIN app.merchant_wallets mw ON mw.id = mwt.merchant_wallet_id
            LEFT JOIN app.customer_wallet_transactions cwt
                   ON cwt.transaction_number = mwt.transaction_number
            LEFT JOIN app.customer_wallet_accounts cwa
                   ON cwa.id = COALESCE(cwt.merchant_account_id,
                       CASE WHEN mwt.reference_type IN ('CUSTOMER_WALLET_TOP_UP',
                                                       'CUSTOMER_WALLET_PROMOTIONAL_BONUS',
                                                       'CUSTOMER_MERCHANT_TRANSFER')
                            THEN mwt.reference_id END)
            LEFT JOIN app.customers customer ON customer.user_id = cwa.customer_id
            LEFT JOIN app.identity_users customer_user ON customer_user.id = cwa.customer_id
            WHERE mw.merchant_id = :merchantId
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR mwt.transaction_type = :transactionType
                   OR mwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR mwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR mwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR mwt.created_at <= :toDate)
            ORDER BY mwt.created_at DESC, mwt.id DESC
            """,
            countQuery = """
            SELECT count(*)
            FROM app.merchant_wallet_transactions mwt
            JOIN app.merchant_wallets mw ON mw.id = mwt.merchant_wallet_id
            WHERE mw.merchant_id = :merchantId
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR mwt.transaction_type = :transactionType
                   OR mwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR mwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR mwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR mwt.created_at <= :toDate)
            """,
            nativeQuery = true)
    Page<MerchantHistoryRow> findHistory(@Param("merchantId") Long merchantId,
                                         @Param("transactionType") String transactionType,
                                         @Param("status") String status,
                                         @Param("fromDate") Instant fromDate,
                                         @Param("toDate") Instant toDate,
                                         Pageable pageable);

    Optional<MerchantWalletTransaction> findByTransactionNumber(String transactionNumber);

    @Query(value = """
            SELECT CAST(mwt.created_at AT TIME ZONE :timeZone AS date) AS "saleDate",
                   count(*) AS "transactionCount",
                   sum(mwt.amount) AS "totalSales"
            FROM app.merchant_wallet_transactions mwt
            WHERE mwt.merchant_wallet_id = (
                  SELECT wallet.id FROM app.merchant_wallets wallet WHERE wallet.merchant_id = :merchantId)
              AND mwt.reference_type = 'CUSTOMER_MERCHANT_TRANSFER'
              AND mwt.transaction_type = 'CREDIT'
              AND mwt.status = 'SUCCESS'
              AND mwt.created_at >= :fromInstant
              AND mwt.created_at < :toInstantExclusive
            GROUP BY 1
            ORDER BY 1 ASC
            """,
            nativeQuery = true)
    java.util.List<DailySalesRow> findDailySales(@Param("merchantId") Long merchantId,
                                                  @Param("fromInstant") Instant fromInstant,
                                                  @Param("toInstantExclusive") Instant toInstantExclusive,
                                                  @Param("timeZone") String timeZone);

    interface DailySalesRow {

        LocalDate getSaleDate();

        long getTransactionCount();

        BigDecimal getTotalSales();
    }

    interface MerchantHistoryRow {

        String getTransactionNumber();

        String getTransactionType();

        String getReferenceType();

        BigDecimal getAmount();

        String getStatus();

        Instant getTransactionDate();

        String getDescription();

        String getTransactionReferenceNumber();

        String getPaymentMethod();

        Long getCustomerUserId();

        String getCustomerName();

        String getCustomerMobileNumber();
    }
}
