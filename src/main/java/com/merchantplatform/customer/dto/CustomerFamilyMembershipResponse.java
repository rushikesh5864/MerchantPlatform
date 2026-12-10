package com.merchantplatform.customer.dto;

public record CustomerFamilyMembershipResponse(
        Long familyId,
        String familyName,
        Long ownerUserId,
        String ownerName,
        String status) {}
