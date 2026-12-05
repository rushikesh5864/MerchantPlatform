package com.merchantplatform.qr.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.qr.entity.MerchantQrCode;
import com.merchantplatform.qr.repository.MerchantQrCodeRepository;

@Service
public class MerchantQrCodeService {

    private final MerchantQrCodeRepository repository;

    public MerchantQrCodeService(MerchantQrCodeRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void createForMerchant(Merchant merchant) {
        // The schema stores the QR payload as text; merchant_code is the stable, unique scanned identifier.
        repository.saveAndFlush(MerchantQrCode.forMerchant(merchant.getId(), merchant.getMerchantCode()));
    }
}
