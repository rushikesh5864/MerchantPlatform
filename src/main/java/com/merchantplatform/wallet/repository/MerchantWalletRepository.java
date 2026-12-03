package com.merchantplatform.wallet.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.wallet.entity.MerchantWallet;

public interface MerchantWalletRepository extends JpaRepository<MerchantWallet, Long> {

    boolean existsByMerchantId(Long merchantId);
}
