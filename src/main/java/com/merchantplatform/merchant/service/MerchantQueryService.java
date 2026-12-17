package com.merchantplatform.merchant.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.merchant.dto.AddressResponse;
import com.merchantplatform.merchant.dto.CategoryResponse;
import com.merchantplatform.merchant.dto.MerchantResponse;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.entity.MerchantCategory;
import com.merchantplatform.merchant.repository.MerchantAddressRepository;
import com.merchantplatform.merchant.repository.MerchantCategoryRepository;

/**
 * Read models for merchants and categories.
 */
@Service
public class MerchantQueryService {

    private final MerchantAccessService accessService;
    private final MerchantCategoryRepository categoryRepository;
    private final MerchantAddressRepository addressRepository;

    public MerchantQueryService(MerchantAccessService accessService, MerchantCategoryRepository categoryRepository,
                                MerchantAddressRepository addressRepository) {
        this.accessService = accessService;
        this.categoryRepository = categoryRepository;
        this.addressRepository = addressRepository;
    }

    /** Merchant details for any ACTIVE member (owner, manager or cashier). Others get 404. */
    @Transactional(readOnly = true)
    public MerchantResponse getForMember(Long merchantId) {
        return toResponse(accessService.requireMember(merchantId).merchant());
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> activeCategories() {
        return categoryRepository.findByStatusOrderByNameAsc(RecordStatus.ACTIVE).stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public MerchantResponse toResponse(Merchant merchant) {
        MerchantCategory category = categoryRepository.findById(merchant.getCategoryId()).orElse(null);
        AddressResponse address = addressRepository.findFirstByMerchantIdAndPrimaryTrue(merchant.getId())
                .map(AddressResponse::from)
                .orElse(null);
        return new MerchantResponse(
                merchant.getId(),
                merchant.getMerchantCode(),
                merchant.getBusinessName(),
                merchant.getBusinessDescription(),
                category == null ? null : category.getCode(),
                category == null ? null : category.getName(),
                merchant.getMobileNumber(),
                merchant.getEmail(),
                merchant.getStatus().name(),
                address,
                merchant.getCreatedAt(),
                merchant.getReviewRatingLink());
    }
}
