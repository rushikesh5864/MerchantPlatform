package com.merchantplatform.merchant.dto;

import java.math.BigDecimal;

import com.merchantplatform.merchant.entity.MerchantAddress;

public record AddressResponse(
        Long id,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String pincode,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean primary) {

    public static AddressResponse from(MerchantAddress address) {
        return new AddressResponse(address.getId(), address.getAddressLine1(), address.getAddressLine2(),
                address.getCity(), address.getState(), address.getPincode(), address.getLatitude(),
                address.getLongitude(), address.isPrimary());
    }
}
