package com.merchantplatform.merchant.repository;

import com.merchantplatform.merchant.dto.ExploreMerchantWebsiteResponse;
import com.merchantplatform.merchant.dto.MerchantOfferDto;
import com.merchantplatform.merchant.dto.MerchantOfferResponse;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.entity.MerchantOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MerchantOfferRepository extends JpaRepository<MerchantOffer, Long> {

    Optional<MerchantOffer> findByMerchantId(int merchantId);


    @Query(value = """
            SELECT 
            mo.title As title, mo.service_name As serviceName, mo.offer_type As offerType,
            mo.discount_value As discountValue, mo.minimum_purchase_amount As minimumPurchaseAmount,
            mo.maximum_discount_amount As maximumDiscountAmount, mo.buy_quantity As buyQuantity,
            mo.get_Quantity As getQuantity, mo.image_url As imageUrl,
            mo.start_date As startDate, mo.end_date As endDate, mo.terms_conditions As termsConditions
            FROM app.merchant_offers mo
            JOIN app.merchants m on mo.merchant_id = m.id
            where m.id = :merchantId
            """,  nativeQuery = true)
    public List<MerchantOfferDto> exploreMerchantWebsiteAgainstMerchantId(
            @Param("merchantId")Long merchantId);
}
