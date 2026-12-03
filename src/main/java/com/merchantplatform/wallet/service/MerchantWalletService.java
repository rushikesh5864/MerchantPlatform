package com.merchantplatform.wallet.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.wallet.entity.MerchantWallet;
import com.merchantplatform.wallet.repository.MerchantWalletRepository;

/**
 * Merchant collection ledger lifecycle. Phase 2 only opens the ledger; money movements arrive in Phase 7.
 */
@Service
public class MerchantWalletService {

    private final MerchantWalletRepository repository;

    public MerchantWalletService(MerchantWalletRepository repository) {
        this.repository = repository;
    }

    /**
     * Opens the merchant's ledger if it does not exist. Callers hold a lock on the merchant row, and
     * {@code UNIQUE(merchant_id)} is the final guard against a duplicate.
     *
     * @return {@code true} if a ledger was created
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean openIfAbsent(Long merchantId) {
        if (repository.existsByMerchantId(merchantId)) {
            return false;
        }
        repository.save(MerchantWallet.openFor(merchantId));
        return true;
    }
}
