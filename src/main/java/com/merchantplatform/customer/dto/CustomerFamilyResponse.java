package com.merchantplatform.customer.dto;

public record CustomerFamilyResponse(
        Long familyId,
        String name,
        Long ownerUserId,
        String status
) {}
