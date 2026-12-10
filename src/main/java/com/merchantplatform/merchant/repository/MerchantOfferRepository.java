package com.merchantplatform.merchant.repository;

import com.merchantplatform.merchant.dto.MerchantOfferResponse;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.entity.MerchantOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantOfferRepository extends JpaRepository<MerchantOffer, Long> {

    Optional<MerchantOffer> findByMerchantId(int merchantId);
}
