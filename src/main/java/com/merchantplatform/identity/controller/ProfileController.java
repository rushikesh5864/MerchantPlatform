package com.merchantplatform.identity.controller;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.identity.dto.ChangePasswordRequest;
import com.merchantplatform.identity.dto.UpdateProfileRequest;
import com.merchantplatform.identity.dto.UserProfileResponse;
import com.merchantplatform.identity.service.ProfileService;
import com.merchantplatform.security.SecurityUtils;

@Tag(name = "My profile")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/me")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @Operation(summary = "Get my profile")
    @GetMapping
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile() {
        return ResponseEntity.ok(ApiResponse.success(profileService.getProfile(SecurityUtils.currentUserId())));
    }

    @Operation(summary = "Update my profile (null fields are left unchanged)")
    @PatchMapping
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Profile updated",
                profileService.updateProfile(SecurityUtils.currentUserId(), request)));
    }

    @Operation(summary = "Change my password")
    @PutMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(SecurityUtils.currentUserId(), request);
        return ResponseEntity.ok(ApiResponse.success("Password changed", null));
    }
}
