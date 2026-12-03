package com.merchantplatform.identity.service;

import java.util.ArrayList;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.audit.AuditAction;
import com.merchantplatform.audit.service.AuditService;
import com.merchantplatform.audit.service.AuditService.AuditEntry;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.service.CustomerProfileService;
import com.merchantplatform.identity.dto.ChangePasswordRequest;
import com.merchantplatform.identity.dto.UpdateProfileRequest;
import com.merchantplatform.identity.dto.UserProfileResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.repository.IdentityUserRepository;

/**
 * The caller's own profile. The user id always comes from the authenticated token, never from the request.
 */
@Slf4j
@Service
public class ProfileService {

    private final IdentityUserRepository userRepository;
    private final CustomerProfileService customerProfileService;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileMapper profileMapper;
    private final AuditService auditService;

    public ProfileService(IdentityUserRepository userRepository, CustomerProfileService customerProfileService,
                          PasswordEncoder passwordEncoder, UserProfileMapper profileMapper, AuditService auditService) {
        this.userRepository = userRepository;
        this.customerProfileService = customerProfileService;
        this.passwordEncoder = passwordEncoder;
        this.profileMapper = profileMapper;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        return profileMapper.toResponse(load(userId));
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        IdentityUser user = load(userId);
        List<String> changed = new ArrayList<>();

        if (request.firstName() != null) {
            user.setFirstName(request.firstName().strip());
            changed.add("firstName");
        }
        if (request.lastName() != null) {
            user.setLastName(AuthService.blankToNull(request.lastName()));
            changed.add("lastName");
        }
        if (request.email() != null) {
            String email = AuthService.normalizeEmail(request.email());
            if (email != null && userRepository.existsByEmailAndIdNot(email, userId)) {
                throw new DuplicateResourceException("Email is already registered");
            }
            user.setEmail(email);
            changed.add("email");
        }
        if (request.profileImageUrl() != null) {
            user.setProfileImageUrl(AuthService.blankToNull(request.profileImageUrl()));
            changed.add("profileImageUrl");
        }
        if (changed.contains("firstName") || changed.contains("lastName")) {
            customerProfileService.syncName(userId, user.fullName());
        }
        if (!changed.isEmpty()) {
            auditService.record(new AuditEntry(userId, null, AuditAction.PROFILE_UPDATED, AuditAction.ENTITY_USER, userId,
                    null, changedFieldsJson(changed)));
        }
        return profileMapper.toResponse(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        IdentityUser user = load(userId);
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessValidationException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessValidationException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        auditService.record(AuditEntry.of(userId, AuditAction.PASSWORD_CHANGED, AuditAction.ENTITY_USER, userId));
        log.info("Password changed for user {}", userId);
    }

    private IdentityUser load(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /** {"changedFields":["email","firstName"]} — field names only, never values. */
    private static String changedFieldsJson(List<String> fields) {
        StringBuilder json = new StringBuilder("{\"changedFields\":[");
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append('"').append(fields.get(i)).append('"');
        }
        return json.append("]}").toString();
    }
}
