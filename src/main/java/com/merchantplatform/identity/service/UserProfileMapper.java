package com.merchantplatform.identity.service;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

import org.springframework.stereotype.Component;

import com.merchantplatform.customer.service.CustomerProfileService;
import com.merchantplatform.identity.config.ProfilePhotoProperties;
import com.merchantplatform.identity.dto.UserProfileResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.merchant.dto.MerchantMembershipResponse;
import com.merchantplatform.merchant.service.MerchantMembershipService;

/**
 * Builds the caller's own profile DTO. Entities are never returned from controllers.
 */
@Component
public class UserProfileMapper {

    private final UserAuthorityService userAuthorityService;
    private final CustomerProfileService customerProfileService;
    private final MerchantMembershipService membershipService;
    private final Path profilePhotoStorageRoot;

    public UserProfileMapper(UserAuthorityService userAuthorityService, CustomerProfileService customerProfileService,
                             MerchantMembershipService membershipService, ProfilePhotoProperties profilePhotoProperties) {
        this.userAuthorityService = userAuthorityService;
        this.customerProfileService = customerProfileService;
        this.membershipService = membershipService;
        this.profilePhotoStorageRoot = profilePhotoProperties.storageDirectory().toAbsolutePath().normalize();
    }

    public UserProfileResponse toResponse(IdentityUser user) {
        List<String> roles = userAuthorityService.activeRoleCodes(user.getId());
        String customerCode = customerProfileService.findCustomerCode(user.getId()).orElse(null);
        List<MerchantMembershipResponse> memberships = membershipService.visibleMemberships(user.getId()).stream()
                .map(MerchantMembershipResponse::from)
                .toList();
        return new UserProfileResponse(
                user.getId(),
                user.getMobileNumber(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                resolveProfileImagePath(user.getProfileImageUrl()),
                user.getType() == null ? null : user.getType().name(),
                user.getStatus().name(),
                roles,
                customerCode,
                memberships,
                user.getLastLoginAt(),
                user.getCreatedAt());
    }

    private String resolveProfileImagePath(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            return null;
        }
        try {
            Path relativePath = Path.of(storedPath);
            if (relativePath.isAbsolute()) {
                throw new IllegalStateException("Stored profile photo path must be relative");
            }
            Path resolvedPath = profilePhotoStorageRoot.resolve(relativePath).normalize();
            if (!resolvedPath.startsWith(profilePhotoStorageRoot) || resolvedPath.equals(profilePhotoStorageRoot)) {
                throw new IllegalStateException("Stored profile photo path is outside the configured storage directory");
            }
            return resolvedPath.toString();
        } catch (InvalidPathException ex) {
            throw new IllegalStateException("Stored profile photo path is invalid", ex);
        }
    }
}
