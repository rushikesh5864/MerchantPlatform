package com.merchantplatform.merchant.dto;

import com.merchantplatform.merchant.entity.MerchantCategory;

public record CategoryResponse(String code, String name, String description) {

    public static CategoryResponse from(MerchantCategory category) {
        return new CategoryResponse(category.getCode(), category.getName(), category.getDescription());
    }
}
