package com.merchantplatform.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Partial update: a {@code null} field is left unchanged. An empty {@code email} or {@code lastName}
 * clears the value. The mobile number cannot be changed here (it is the login identifier).
 */
public record UpdateProfileRequest(
        @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "must not be blank")
        String firstName,
        @Size(max = 100)
        String lastName,
        @Email @Size(max = 255)
        String email,
        @Size(max = 2048) @Pattern(regexp = "^(https://\\S+)?$", message = "must be an https URL")
        String profileImageUrl) {
}
