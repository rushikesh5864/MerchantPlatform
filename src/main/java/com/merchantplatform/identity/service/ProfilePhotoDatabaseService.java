package com.merchantplatform.identity.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;

/**
 * Reads and updates profile-photo paths on the canonical identity user record.
 */
@Service
public class ProfilePhotoDatabaseService {

    private final IdentityUserRepository userRepository;

    public ProfilePhotoDatabaseService(IdentityUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public String findPath(UserType userType, Long userId) {
        IdentityUser user = findUser(userType, userId);
        String path = user.getProfileImageUrl();
        if (path == null || path.isBlank()) {
            throw new ResourceNotFoundException("Profile photo not found");
        }
        return path;
    }

    @Transactional(readOnly = true)
    public void requireUser(UserType userType, Long userId) {
        findUser(userType, userId);
    }

    @Transactional
    public String updatePath(UserType userType, Long userId, String newPath) {
        IdentityUser user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        requireType(user, userType);
        String oldPath = user.getProfileImageUrl();
        user.setProfileImageUrl(newPath);
        return oldPath;
    }

    private IdentityUser findUser(UserType userType, Long userId) {
        IdentityUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        requireType(user, userType);
        return user;
    }

    private static void requireType(IdentityUser user, UserType userType) {
        if (user.getType() != userType) {
            throw new ResourceNotFoundException("User not found");
        }
    }
}
