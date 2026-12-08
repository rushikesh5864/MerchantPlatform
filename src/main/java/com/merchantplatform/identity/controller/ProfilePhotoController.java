package com.merchantplatform.identity.controller;

import jakarta.validation.constraints.Positive;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.identity.service.ProfilePhotoService;

@Tag(name = "Profile photos")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/profile-photos")
public class ProfilePhotoController {

    private final ProfilePhotoService profilePhotoService;

    public ProfilePhotoController(ProfilePhotoService profilePhotoService) {
        this.profilePhotoService = profilePhotoService;
    }

    @Operation(summary = "Upload or replace a user's profile photo")
    @PutMapping(path = "/{userType}/{userId}", consumes = "multipart/form-data")
    public ResponseEntity<Void> updatePhoto(@PathVariable String userType,
                                            @PathVariable @Positive Long userId,
                                            @RequestParam("file") MultipartFile file) {
        profilePhotoService.update(userType, userId, file);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Retrieve a user's profile photo")
    @GetMapping("/{userType}/{userId}")
    public ResponseEntity<Resource> getPhoto(@PathVariable String userType,
                                              @PathVariable @Positive Long userId) {
        ProfilePhotoService.DownloadPhoto photo = profilePhotoService.get(userType, userId);
        return ResponseEntity.ok()
                .contentType(photo.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(photo.resource());
    }
}
