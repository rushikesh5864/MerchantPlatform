package com.merchantplatform.qr.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.qr.entity.MerchantQrCode;

public interface MerchantQrCodeRepository extends JpaRepository<MerchantQrCode, Long> {

    boolean existsByMerchantId(Long merchantId);
}
