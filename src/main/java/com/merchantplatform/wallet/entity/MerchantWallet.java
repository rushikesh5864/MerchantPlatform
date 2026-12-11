package com.merchantplatform.wallet.entity;

import java.math.BigDecimal;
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
 * Maps {@code app.merchant_wallets}: the merchant collection ledger header (one per merchant).
 * Created with the merchant during registration. Balances are changed only by the payment flows (Phase 7).
 */
@Entity
@Table(name = "merchant_wallets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantWallet {

    public static final String DEFAULT_CURRENCY = "INR";

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "merchant_wallets_seq")
    @SequenceGenerator(name = "merchant_wallets_seq", sequenceName = "merchant_wallets_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private Long merchantId;

    @Column(name = "currency", nullable = false, length = 3, columnDefinition = "bpchar(3)")
    private String currency;

    @Column(name = "total_sales", nullable = false, precision = 19, scale = 4, columnDefinition = "numeric(19,4)")
    private BigDecimal totalSales;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    @Column(name = "wallet_balance", nullable = false, precision = 19, scale = 4, columnDefinition = "numeric(19,4)")
    private BigDecimal walletBalance;

    public static MerchantWallet openFor(Long merchantId) {
        MerchantWallet wallet = new MerchantWallet();
        wallet.merchantId = merchantId;
        wallet.currency = DEFAULT_CURRENCY;
        wallet.totalSales = BigDecimal.ZERO.setScale(4);
        wallet.walletBalance = BigDecimal.ZERO.setScale(4);
        wallet.status = "ACTIVE";
        return wallet;
    }

    public void credit(BigDecimal amount) {
        totalSales = totalSales.add(amount);
        walletBalance = totalSales;
    }

    public void creditWalletBalance(BigDecimal amount) {
        walletBalance = walletBalance.add(amount);
    }

    public void recordCustomerSale(BigDecimal amount) {
        totalSales = totalSales.add(amount);
        walletBalance = walletBalance.subtract(amount);
    }

    public void recordGuestSale(BigDecimal amount) {
        totalSales = totalSales.add(amount);
    }
}
