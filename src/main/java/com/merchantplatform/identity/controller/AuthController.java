package com.merchantplatform.identity.controller;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.identity.dto.AuthTokenResponse;
import com.merchantplatform.identity.dto.CustomerRegistrationRequest;
import com.merchantplatform.identity.dto.LoginRequest;
import com.merchantplatform.identity.dto.OtpRequest;
import com.merchantplatform.identity.dto.OtpRequestResponse;
import com.merchantplatform.identity.dto.ResetPasswordRequest;
import com.merchantplatform.identity.dto.StaffLoginRequest;
import com.merchantplatform.identity.enums.LoginPortal;
import com.merchantplatform.identity.service.AuthService;
import com.merchantplatform.security.SecurityUtils;

@Tag(name = "Authentication")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/auth")
public class AuthController {

    private static final String LOGIN_SUCCESSFUL = "Login successful";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Request an OTP (REGISTER or RESET_PASSWORD)")
    @SecurityRequirements
    @PostMapping("/otp/request")
    public ResponseEntity<ApiResponse<OtpRequestResponse>> requestOtp(@Valid @RequestBody OtpRequest request) {
        return ResponseEntity.ok(ApiResponse.success("If the request is valid, an OTP has been sent",
                authService.requestOtp(request)));
    }

    @Operation(summary = "Register a customer with an OTP-verified mobile number")
    @SecurityRequirements
    @PostMapping("/register/customer")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> registerCustomer(
            @Valid @RequestBody CustomerRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful", authService.registerCustomer(request)));
    }

    @Operation(summary = "Log in (any active account); the response lists roles and merchant memberships")
    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(LOGIN_SUCCESSFUL, authService.login(request, LoginPortal.ANY)));
    }

    @Operation(summary = "Customer app login (requires the CUSTOMER role)")
    @SecurityRequirements
    @PostMapping("/login/customer")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> loginCustomer(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(LOGIN_SUCCESSFUL, authService.login(request, LoginPortal.CUSTOMER)));
    }

    @Operation(summary = "Merchant-owner portal login (requires an active owner membership)")
    @SecurityRequirements
    @PostMapping("/login/merchant")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> loginMerchant(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(LOGIN_SUCCESSFUL, authService.login(request, LoginPortal.MERCHANT)));
    }

    @Operation(summary = "Staff app login (requires an active manager or cashier membership)")
    @SecurityRequirements
    @PostMapping("/login/staff")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> loginStaff(@Valid @RequestBody StaffLoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success(LOGIN_SUCCESSFUL, authService.loginStaff(request)));
    }

    @Operation(summary = "Reset the password with an OTP")
    @SecurityRequirements
    @PostMapping("/password/reset")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.ok(ApiResponse.success("Password has been reset", null));
    }

    @Operation(summary = "Log out (the client must discard its token; it expires within its lifetime)")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        authService.logout(SecurityUtils.currentUserId());
        return ResponseEntity.ok(ApiResponse.success("Logged out", null));
    }
}
