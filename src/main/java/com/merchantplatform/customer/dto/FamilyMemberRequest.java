package com.merchantplatform.customer.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.merchantplatform.identity.dto.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FamilyMemberRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank
        @Pattern(regexp = ValidationPatterns.MOBILE_INPUT, message = "must be a valid mobile number")
        String mobNo,
        @JsonAlias("Relation")
        @NotBlank @Size(max = 50) String relation,
        @Email @Size(max = 255) String email,
        @Size(max = 7) String gender,
        @Size(max = 100) List<@NotNull @Positive Long> walletAccountIds

) {}
