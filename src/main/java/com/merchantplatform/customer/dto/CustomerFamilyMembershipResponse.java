package com.merchantplatform.customer.dto;

import java.util.List;

public record CustomerFamilyMembershipResponse(
        Long familyId,
        String familyName,
        Long ownerUserId,
        String ownerName,
        String status,
        List<String> merchantNames) {}
