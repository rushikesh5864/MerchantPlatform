package com.merchantplatform.identity.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.InvalidCredentialsException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.identity.dto.CheckoutPinValidationRequest;
import com.merchantplatform.identity.dto.CheckoutPinValidationResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.repository.IdentityUserRepository;

@Service
public class CheckoutPinService {

    private final IdentityUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public CheckoutPinService(IdentityUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public CheckoutPinValidationResponse validate(Long userId, CheckoutPinValidationRequest request) {
        IdentityUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        String passwordHash = user.getPasswordHash();
        if (passwordHash == null || !passwordEncoder.matches(request.checkoutPin(), passwordHash)) {
            throw new InvalidCredentialsException("Checkout PIN is incorrect");
        }
        return new CheckoutPinValidationResponse(true);
    }
}
