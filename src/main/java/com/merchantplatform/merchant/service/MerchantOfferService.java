package com.merchantplatform.merchant.service;

import com.merchantplatform.merchant.dto.MerchantOfferRequest;
import com.merchantplatform.merchant.dto.MerchantOfferResponse;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.entity.MerchantOffer;
import com.merchantplatform.merchant.repository.MerchantOfferRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
public class MerchantOfferService {

    private MerchantOfferRepository merchantOfferRepository;

    public MerchantOfferService(MerchantOfferRepository merchantOfferRepository) {
        this.merchantOfferRepository = merchantOfferRepository;
    }

    public MerchantOfferResponse createOfferAgainstMerchantId(MerchantOfferRequest request) {
        if (request.merchantId() != null) {
            log.info("Creating offer for merchantId: {} with details: {}", request.merchantId(),
                    request.toString());
            // Implement the logic to create an offer for the merchant here
            MerchantOffer merchantOffer = new MerchantOffer();
            merchantOffer.setMerchantId(request.merchantId());
            merchantOffer.setTitle(request.title());
            merchantOffer.setDescription(request.description());
            merchantOffer.setServiceName(request.serviceName());
            merchantOffer.setOfferType(request.offerType());
            merchantOffer.setDiscountValue(request.discountValue());
            merchantOffer.setMinimumPurchaseAmount(request.minimumPurchaseAmount());
            merchantOffer.setMaximumDiscountAmount(request.maximumDiscountAmount());
            merchantOffer.setBuyQuantity(request.buyQuantity());
            merchantOffer.setGetQuantity(request.getQuantity());
            merchantOffer.setImageUrl(request.imageUrl());
            merchantOffer.setStartDate(request.startDate());
            merchantOffer.setEndDate(request.endDate());
            merchantOffer.setCreatedAt(Instant.now());
            merchantOffer.setUpdatedAt(Instant.now());
            merchantOffer.setStatus(request.status());

            // Save the merchantOffer to the database (this is just a placeholder)
            merchantOfferRepository.save(merchantOffer);
            return new MerchantOfferResponse(); // Replace with actual response object
        } else {
            log.error("Invalid request: {}", request);
            throw new IllegalArgumentException("Invalid request data, merchantId is required");
        }
    }

    public MerchantOfferResponse getOfferAgainstMerchantId(int merchantId) {

        MerchantOffer offer = merchantOfferRepository
                .findByMerchantId(merchantId)
                .orElseThrow(() -> new RuntimeException(
                        "Offer not found for merchantId: " + merchantId
                ));

        return toMerchantOfferResponse(offer);
    }

    private MerchantOfferResponse toMerchantOfferResponse(MerchantOffer offer) {

        return new MerchantOfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                offer.getServiceName(),
                offer.getOfferType(),
                offer.getDiscountValue(),
                offer.getMinimumPurchaseAmount(),
                offer.getMaximumDiscountAmount(),
                offer.getBuyQuantity(),
                offer.getGetQuantity(),
                offer.getImageUrl(),
                offer.getStartDate(),
                offer.getEndDate(),
                offer.getTermsConditions(),
                offer.getStatus(),
                offer.getMerchantId()
        );
    }
}