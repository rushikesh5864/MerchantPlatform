package com.merchantplatform.identity.service;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.customer.dto.CustomerSearchResponse;
import com.merchantplatform.identity.dto.CategoryRequest;
import com.merchantplatform.identity.dto.CategoryResponse;
import com.merchantplatform.identity.dto.CategorySearchResponse;
import com.merchantplatform.merchant.dto.MerchantCategoryDetailsDto;
import com.merchantplatform.merchant.dto.MerchantDetailsDto;
import com.merchantplatform.merchant.dto.MerchantOfferRequest;
import com.merchantplatform.merchant.dto.MerchantOfferResponse;
import com.merchantplatform.merchant.entity.MerchantCategory;
import com.merchantplatform.merchant.entity.MerchantOffer;
import com.merchantplatform.merchant.repository.MerchantCategoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
public class CategoryService {

    private MerchantCategoryRepository merchantCategoryRepository;

    public CategoryService(MerchantCategoryRepository merchantCategoryRepository) {
        this.merchantCategoryRepository = merchantCategoryRepository;
    }

    public CategoryResponse addOrUpdateCategory(CategoryRequest request) {
        if (request.getId() != null) {
            MerchantCategory existingCategory = merchantCategoryRepository.findById(request.getId())
                    .orElseThrow(() -> new RuntimeException("Category not found for update : " + request.getId()));

            existingCategory.setCode(request.getCode());
            existingCategory.setName(request.getName());
            existingCategory.setDescription(request.getDescription());
            existingCategory.setUpdatedAt(Instant.now());
            existingCategory.setStatus(request.getStatus());

            merchantCategoryRepository.save(existingCategory);
            log.info("Category {} updated successfully for : code {}, name {}", existingCategory.getId(),
                    existingCategory.getCode(), existingCategory.getName());
            return toCategoryResponse(existingCategory);
        } else {
            MerchantCategory merchantCategory = new MerchantCategory();
            merchantCategory.setCode(request.getCode());
            merchantCategory.setName(request.getName());
            merchantCategory.setDescription(request.getDescription());
            merchantCategory.setStatus(request.getStatus());
            merchantCategory.setCreatedAt(Instant.now());

            merchantCategoryRepository.save(merchantCategory);
            log.info("Category {} created successfully for : code {}, name {}", merchantCategory.getId(),
                    merchantCategory.getCode(), merchantCategory.getName());

            return toCategoryResponse(merchantCategory);
        }
    }

    public CategoryResponse inactiveCategory(Long categoryId) {
        MerchantCategory existingCategory = merchantCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new RuntimeException("Category not found for categoryId: " + categoryId));

        existingCategory.setStatus(RecordStatus.INACTIVE);
        existingCategory.setUpdatedAt(Instant.now());

        merchantCategoryRepository.save(existingCategory);
        return toCategoryResponse(existingCategory);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryAgainstCategoryId(Long categoryId) {
        return merchantCategoryRepository.findById(categoryId).map(this::toCategoryResponse)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));
    }

    @Transactional(readOnly = true)
    public Page<CategoryResponse> getAllCategoryDetails(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        return merchantCategoryRepository.findAll(pageable)
                .map(this::toCategoryResponse);
    }

    private CategoryResponse toCategoryResponse(MerchantCategory merchantCategory) {
        return new CategoryResponse(
                merchantCategory.getId(),
                merchantCategory.getCode(),
                merchantCategory.getName(),
                merchantCategory.getDescription(),
                merchantCategory.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public Page<CategorySearchResponse> searchCategories(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<CategorySearchResponse> results =
                merchantCategoryRepository.searchCategories(search, pageable);
        return results;
    }
}