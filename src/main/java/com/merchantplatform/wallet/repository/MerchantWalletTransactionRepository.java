package com.merchantplatform.wallet.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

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
                   CASE WHEN mwt.reference_type = 'GUEST_CHECKOUT' THEN 'Guest'
                        WHEN mwt.reference_type = 'CUSTOMER_GUEST_CHECKOUT' THEN customer.name
                        ELSE COALESCE(NULLIF(TRIM(CONCAT_WS(' ', initiator.first_name, initiator.last_name)), ''),
                                      initiator_customer.name, customer.name)
                   END AS "customerName",
                   NULLIF(TRIM(CONCAT_WS(' ', initiator.first_name, initiator.last_name)), '')
                       AS "performedByName",
                   cwa.customer_id AS "walletOwnerUserId",
                   COALESCE(NULLIF(TRIM(CONCAT_WS(' ', wallet_owner.first_name, wallet_owner.last_name)), ''),
                            customer.name) AS "walletOwnerName",
                   mwt.performed_by_user_id AS "performedByUserId",
                   customer_user.mobile_number AS "customerMobileNumber",
                   mwt.staff_id AS "staffId",
                   NULLIF(TRIM(CONCAT_WS(' ', staff_user.first_name, staff_user.last_name)), '')
                       AS "staffName"
            FROM app.merchant_wallet_transactions mwt
            JOIN app.merchant_wallets mw ON mw.id = mwt.merchant_wallet_id
            LEFT JOIN app.customer_wallet_transactions cwt
                   ON cwt.transaction_number = mwt.transaction_number
            LEFT JOIN app.customer_wallet_accounts cwa
                   ON cwa.id = COALESCE(cwt.merchant_account_id,
                       CASE WHEN mwt.reference_type IN ('CUSTOMER_WALLET_TOP_UP',
                                                       'CUSTOMER_WALLET_PROMOTIONAL_BONUS',
                                                       'CUSTOMER_MERCHANT_TRANSFER')
                            THEN mwt.reference_id
                            WHEN mwt.reference_type = 'CUSTOMER_GUEST_CHECKOUT'
                            THEN mwt.reference_id END)
            LEFT JOIN app.customers customer ON customer.user_id = cwa.customer_id
            LEFT JOIN app.identity_users customer_user ON customer_user.id = cwa.customer_id
            LEFT JOIN app.identity_users wallet_owner ON wallet_owner.id = cwa.customer_id
            LEFT JOIN app.identity_users initiator ON initiator.id = mwt.performed_by_user_id
            LEFT JOIN app.customers initiator_customer ON initiator_customer.user_id = mwt.performed_by_user_id
            LEFT JOIN app.merchant_staff staff ON staff.id = mwt.staff_id
            LEFT JOIN app.identity_users staff_user ON staff_user.id = staff.user_id
            WHERE mw.merchant_id = :merchantId
              AND (CAST(:customerUserId AS bigint) IS NULL OR cwa.customer_id = :customerUserId)
              AND (CAST(:staffId AS bigint) IS NULL OR mwt.staff_id = :staffId)
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR mwt.transaction_type = :transactionType
                   OR mwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR mwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR mwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR mwt.created_at <= :toDate)
            ORDER BY mwt.created_at DESC, mwt.id DESC
            """,
            countQuery = """
            SELECT count(DISTINCT mwt.id)
            FROM app.merchant_wallet_transactions mwt
            JOIN app.merchant_wallets mw ON mw.id = mwt.merchant_wallet_id
            LEFT JOIN app.customer_wallet_transactions cwt
                   ON cwt.transaction_number = mwt.transaction_number
            LEFT JOIN app.customer_wallet_accounts cwa
                   ON cwa.id = COALESCE(cwt.merchant_account_id,
                       CASE WHEN mwt.reference_type IN ('CUSTOMER_WALLET_TOP_UP',
                                                       'CUSTOMER_WALLET_PROMOTIONAL_BONUS',
                                                       'CUSTOMER_MERCHANT_TRANSFER')
                            THEN mwt.reference_id
                            WHEN mwt.reference_type = 'CUSTOMER_GUEST_CHECKOUT'
                            THEN mwt.reference_id END)
            WHERE mw.merchant_id = :merchantId
              AND (CAST(:customerUserId AS bigint) IS NULL OR cwa.customer_id = :customerUserId)
              AND (CAST(:staffId AS bigint) IS NULL OR mwt.staff_id = :staffId)
              AND (CAST(:transactionType AS varchar) IS NULL
                   OR mwt.transaction_type = :transactionType
                   OR mwt.reference_type = :transactionType)
              AND (CAST(:status AS varchar) IS NULL OR mwt.status = :status)
              AND (CAST(:fromDate AS timestamptz) IS NULL OR mwt.created_at >= :fromDate)
              AND (CAST(:toDate AS timestamptz) IS NULL OR mwt.created_at <= :toDate)
            """,
            nativeQuery = true)
    Page<MerchantHistoryRow> findHistory(@Param("merchantId") Long merchantId,
                                         @Param("customerUserId") Long customerUserId,
                                         @Param("staffId") Long staffId,
                                         @Param("transactionType") String transactionType,
                                         @Param("status") String status,
                                         @Param("fromDate") Instant fromDate,
                                         @Param("toDate") Instant toDate,
                                         Pageable pageable);

    Optional<MerchantWalletTransaction> findByTransactionNumber(String transactionNumber);

    Optional<MerchantWalletTransaction> findByPerformedByUserIdAndIdempotencyKey(Long performedByUserId,
                                                                                  UUID idempotencyKey);

    @Query(value = """
            SELECT CAST(mwt.created_at AT TIME ZONE :timeZone AS date) AS "saleDate",
                   count(*) AS "transactionCount",
                   sum(mwt.amount) AS "totalSales"
            FROM app.merchant_wallet_transactions mwt
            WHERE mwt.merchant_wallet_id = (
                  SELECT wallet.id FROM app.merchant_wallets wallet WHERE wallet.merchant_id = :merchantId)
              AND mwt.reference_type IN (
                  'CUSTOMER_MERCHANT_TRANSFER', 'GUEST_CHECKOUT', 'CUSTOMER_GUEST_CHECKOUT')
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

        String getGuestMobileNumber();

        Long getCustomerUserId();

        String getCustomerName();

        String getPerformedByName();

        Long getWalletOwnerUserId();

        String getWalletOwnerName();

        Long getPerformedByUserId();

        String getCustomerMobileNumber();

        Long getStaffId();

        String getStaffName();
    }
}
