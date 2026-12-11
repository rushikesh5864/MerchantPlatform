package com.merchantplatform.merchant.service;

import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.entity.MerchantOffer;
import com.merchantplatform.merchant.repository.MerchantAddressRepository;
import com.merchantplatform.merchant.repository.MerchantOfferRepository;
import com.merchantplatform.merchant.repository.MerchantRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
public class MerchantOfferService {

    private MerchantOfferRepository merchantOfferRepository;
    private MerchantRepository merchantRepository;
    private MerchantAddressRepository merchantAddressRepository;

    public MerchantOfferService(MerchantOfferRepository merchantOfferRepository, MerchantRepository merchantRepository,
                                MerchantAddressRepository merchantAddressRepository) {
        this.merchantOfferRepository = merchantOfferRepository;
        this.merchantRepository = merchantRepository;
        this.merchantAddressRepository = merchantAddressRepository;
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

    public ExploreMerchantWebsiteResponse exploreMerchantWebsiteAgainstMerchantId(Long merchantId) {
        MerchantDto merchant = merchantRepository.findById(merchantId)
                .map(m -> new MerchantDto(
                        m.getId(),
                        m.getCategoryId(),
                        m.getOwnerUserId(),
                        m.getMobileNumber(),
                        m.getBusinessName(),
                        m.getBusinessDescription(),
                        m.getEmail(),
                        m.getStatus(),
                        m.getMerchantCode(),
                        m.getQrCodePath()
                ))
                .orElseThrow(() -> new RuntimeException("Merchant not found for merchantId: " + merchantId));

        AddressResponse addressResponse = merchantAddressRepository.findByMerchantIdAndPrimaryTrue(merchantId)
                .map(address -> new AddressResponse(
                        address.id(),
                        address.addressLine1(),
                        address.addressLine2(),
                        address.city(),
                        address.state(),
                        address.pincode(),
                        address.latitude(),
                        address.longitude(),
                        address.primary()
                ))
                .orElseThrow(() -> new RuntimeException("Address not found for merchantId: " + merchantId));

        List<MerchantOfferDto> exploreMerchantWebsiteResponseList=
                merchantOfferRepository.exploreMerchantWebsiteAgainstMerchantId(merchantId);

        ExploreMerchantWebsiteResponse exploreMerchantWebsiteResponse = new ExploreMerchantWebsiteResponse();
        exploreMerchantWebsiteResponse.setMerchantDto((merchant));
        exploreMerchantWebsiteResponse.setAddressResponse(addressResponse);
        exploreMerchantWebsiteResponse.setMerchantOfferDtoList(exploreMerchantWebsiteResponseList);

        return exploreMerchantWebsiteResponse;
    }


    public MerchantOfferResponse updateOffer(Long offerId, MerchantOfferRequest request) {
        if(offerId != null && request != null) {
            log.info("Updating offer for offerId: {} with details: {}", offerId, request.toString());
            MerchantOffer existingOffer = merchantOfferRepository.findById(offerId)
                    .orElseThrow(() -> new RuntimeException("Offer not found for offerId: " + offerId));

            existingOffer.setTitle(request.title());
            existingOffer.setDescription(request.description());
            existingOffer.setServiceName(request.serviceName());
            existingOffer.setOfferType(request.offerType());
            existingOffer.setDiscountValue(request.discountValue());
            existingOffer.setMinimumPurchaseAmount(request.minimumPurchaseAmount());
            existingOffer.setMaximumDiscountAmount(request.maximumDiscountAmount());
            existingOffer.setBuyQuantity(request.buyQuantity());
            existingOffer.setGetQuantity(request.getQuantity());
            existingOffer.setImageUrl(request.imageUrl());
            existingOffer.setStartDate(request.startDate());
            existingOffer.setEndDate(request.endDate());
            existingOffer.setUpdatedAt(Instant.now());
            existingOffer.setStatus(request.status());

            merchantOfferRepository.save(existingOffer);
            return toMerchantOfferResponse(existingOffer);
        } else {
            log.error("Invalid request: {}", request);
            throw new IllegalArgumentException("Invalid request data, offerId is required");
        }
    }

    public MerchantOfferResponse inactiveOffer(Long offerId, String status) {
        MerchantOffer existingOffer = merchantOfferRepository.findById(offerId)
                .orElseThrow(() -> new RuntimeException("Offer not found for offerId: " + offerId));

        existingOffer.setStatus(status);
        existingOffer.setUpdatedAt(Instant.now());

        merchantOfferRepository.save(existingOffer);
        return toMerchantOfferResponse(existingOffer);
    }
}