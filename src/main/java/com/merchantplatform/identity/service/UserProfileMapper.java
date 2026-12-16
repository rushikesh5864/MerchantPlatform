package com.merchantplatform.identity.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.merchantplatform.customer.service.CustomerProfileService;
import com.merchantplatform.identity.dto.UserProfileResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.merchant.dto.MerchantMembershipResponse;
import com.merchantplatform.merchant.service.MerchantMembershipService;

/**
 * Builds the caller's own profile DTO. Entities are never returned from controllers.
 */
//@Component
//public class UserProfileMapper {
//
//    private final UserAuthorityService userAuthorityService;
//    private final CustomerProfileService customerProfileService;
//    private final MerchantMembershipService membershipService;
//    private final ProfilePhotoUrlBuilder profilePhotoUrlBuilder;
//
//    public UserProfileMapper(UserAuthorityService userAuthorityService, CustomerProfileService customerProfileService,
//                             MerchantMembershipService membershipService, ProfilePhotoUrlBuilder profilePhotoUrlBuilder) {
//        this.userAuthorityService = userAuthorityService;
//        this.customerProfileService = customerProfileService;
//        this.membershipService = membershipService;
//        this.profilePhotoUrlBuilder = profilePhotoUrlBuilder;
//    }
//
//    public UserProfileResponse toResponse(IdentityUser user) {
//        List<String> roles = userAuthorityService.activeRoleCodes(user.getId());
//        String customerCode = customerProfileService.findCustomerCode(user.getId()).orElse(null);
//        List<MerchantMembershipResponse> memberships = membershipService.visibleMemberships(user.getId()).stream()
//                .map(MerchantMembershipResponse::from)
//                .toList();
//        return new UserProfileResponse(
//                user.getId(),
//                user.getMobileNumber(),
//                user.getEmail(),
//                user.getFirstName(),
//                user.getLastName(),
//                profilePhotoUrlBuilder.toUrl(user.getId(), user.getProfileImageUrl()),
//                user.getType() == null ? null : user.getType().name(),
//                user.getStatus().name(),
//                roles,
//                customerCode,
//                memberships,
//                user.getLastLoginAt(),
//                user.getCreatedAt());
//    }
//
//}


@Component
public class UserProfileMapper {

    private final UserAuthorityService userAuthorityService;
    private final CustomerProfileService customerProfileService;
    private final MerchantMembershipService membershipService;
    private final ProfilePhotoUrlBuilder profilePhotoUrlBuilder;

    public UserProfileMapper(
            UserAuthorityService userAuthorityService,
            CustomerProfileService customerProfileService,
            MerchantMembershipService membershipService,
            ProfilePhotoUrlBuilder profilePhotoUrlBuilder) {

        this.userAuthorityService = userAuthorityService;
        this.customerProfileService = customerProfileService;
        this.membershipService = membershipService;
        this.profilePhotoUrlBuilder = profilePhotoUrlBuilder;
    }

    public UserProfileResponse toResponse(IdentityUser user) {

        List<String> roles =
                userAuthorityService.activeRoleCodes(user.getId());

        String customerCode =
                customerProfileService.findCustomerCode(user.getId())
                        .orElse(null);

        List<MerchantMembershipResponse> memberships =
                membershipService.visibleMemberships(user.getId())
                        .stream()
                        .map(MerchantMembershipResponse::from)
                        .toList();

        // NEW: Read profile photo details
        ProfilePhotoUrlBuilder.ProfilePhotoData photoData =
                profilePhotoUrlBuilder.toImageData(
                        user.getId(),
                        user.getProfileImageUrl()
                );

        return new UserProfileResponse(
                user.getId(),
                user.getMobileNumber(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),

                // UPDATED: Existing URL
                photoData.imageUrl(),

                // NEW: Base64 image
                photoData.imageBase64(),

                // NEW: Image content type
                photoData.contentType(),

                user.getType() == null ? null : user.getType().name(),
                user.getStatus().name(),
                roles,
                customerCode,
                memberships,
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}

