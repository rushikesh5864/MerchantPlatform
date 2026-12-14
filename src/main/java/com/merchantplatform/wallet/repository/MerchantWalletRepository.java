package com.merchantplatform.wallet.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.wallet.entity.MerchantWallet;

public interface MerchantWalletRepository extends JpaRepository<MerchantWallet, Long> {

    boolean existsByMerchantId(Long merchantId);

    @Modifying
    @Query(value = """
            insert into app.merchant_wallets (merchant_id)
            values (:merchantId)
            on conflict (merchant_id) do nothing
            """, nativeQuery = true)
    int createIfAbsent(@Param("merchantId") Long merchantId);

    @Query(value = """
            SELECT wallet.wallet_balance AS "walletBalance",
                   wallet.total_sales AS "totalSales",
                   wallet.currency AS "currency",
                   (SELECT count(*)
                      FROM app.customer_merchant_customers relationship
                     WHERE relationship.merchant_id = wallet.merchant_id) AS "totalCustomerCount"
            FROM app.merchant_wallets wallet
            WHERE wallet.merchant_id = :merchantId
            """, nativeQuery = true)
    Optional<DashboardSummaryRow> findDashboardSummary(@Param("merchantId") Long merchantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select wallet from MerchantWallet wallet where wallet.merchantId = :merchantId")
    Optional<MerchantWallet> findByMerchantIdForUpdate(@Param("merchantId") Long merchantId);

    interface DashboardSummaryRow {

        java.math.BigDecimal getWalletBalance();

        java.math.BigDecimal getTotalSales();

        String getCurrency();

        long getTotalCustomerCount();
    }
}
