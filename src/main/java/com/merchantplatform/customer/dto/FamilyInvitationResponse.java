package com.merchantplatform.customer.dto;

import java.time.Instant;

public record FamilyInvitationResponse(
        Long invitationId,
        Long customerFamilyId,
        String familyName,
        Long ownerUserId,
        String ownerName,
        String ownerMobileNumber,
        String relation,
        String status,
        Instant expiresAt) {}
