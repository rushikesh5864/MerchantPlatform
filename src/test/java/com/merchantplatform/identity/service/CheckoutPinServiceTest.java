package com.merchantplatform.identity.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.merchantplatform.common.exception.InvalidCredentialsException;
import com.merchantplatform.identity.dto.CheckoutPinValidationRequest;
import com.merchantplatform.identity.dto.CheckoutPinValidationResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;

import static org.mockito.Mockito.mock;

class CheckoutPinServiceTest {

    private final IdentityUserRepository userRepository = mock(IdentityUserRepository.class);
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private CheckoutPinService service;

    @BeforeEach
    void setUp() {
        service = new CheckoutPinService(userRepository, passwordEncoder);
    }

    @Test
    void validatesPinAgainstStoredPasswordHash() {
        IdentityUser user = IdentityUser.create(
                "+14155550123", "Customer", null, null, passwordEncoder.encode("1234"),
                UserType.CUSTOMER, UserStatus.ACTIVE);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        CheckoutPinValidationResponse response = service.validate(42L, new CheckoutPinValidationRequest("1234"));

        assertEquals(new CheckoutPinValidationResponse(true), response);
        verify(userRepository).findById(42L);
    }

    @Test
    void rejectsIncorrectPinWithoutAcceptingPlainTextHashComparison() {
        IdentityUser user = IdentityUser.create(
                "+14155550123", "Customer", null, null, passwordEncoder.encode("1234"),
                UserType.CUSTOMER, UserStatus.ACTIVE);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class,
                () -> service.validate(42L, new CheckoutPinValidationRequest("0000")));
    }

    @Test
    void rejectsWhenUserHasNoStoredPasswordHash() {
        IdentityUser user = IdentityUser.create(
                "+14155550123", "Customer", null, null, null, UserType.CUSTOMER, UserStatus.ACTIVE);
        when(userRepository.findById(42L)).thenReturn(Optional.of(user));

        assertThrows(InvalidCredentialsException.class,
                () -> service.validate(42L, new CheckoutPinValidationRequest("1234")));
    }

    @Test
    void requestStringRepresentationNeverContainsPin() {
        CheckoutPinValidationRequest request = new CheckoutPinValidationRequest("1234");

        org.junit.jupiter.api.Assertions.assertFalse(request.toString().contains("1234"));
    }
}
