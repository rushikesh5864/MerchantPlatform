package com.merchantplatform.customer.dto;

import com.merchantplatform.customer.entity.CustomerFamilyMember;
import com.merchantplatform.identity.entity.IdentityUser;

public record FamilyMemberResponse(
        Long familyMemberId,
        Long customerId,
        String name,
        String mobNo,
        String relation,
        String email,
        Long invitationId,
        String status
) {
    public static FamilyMemberResponse from(
            Long customerId, CustomerFamilyMember member, IdentityUser user) {
        return new FamilyMemberResponse(
                member.getId(),
                customerId,
                user.fullName(),
                user.getMobileNumber(),
                member.getRelationship(),
                user.getEmail(),
                null,
                member.getStatus()
        );
    }

    public static FamilyMemberResponse invited(
            Long invitationId, String name, String mobileNumber, String relation, String email) {
        return new FamilyMemberResponse(
                null, null, name, mobileNumber, relation, email, invitationId, "PENDING");
    }
}
