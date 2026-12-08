package com.merchantplatform.identity.service;

import org.springframework.stereotype.Component;

import com.merchantplatform.identity.dto.AuthTokenResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.security.JwtTokenService;
import com.merchantplatform.security.JwtTokenService.IssuedToken;

import java.io.IOException;

/**
 * Issues the access token and builds the login response (token + own profile with roles and memberships).
 * Shared by customer, merchant and staff sign-in and registration flows.
 */
@Component
public class AuthSessionFactory {

    private final JwtTokenService jwtTokenService;
    private final UserProfileMapper profileMapper;

    public AuthSessionFactory(JwtTokenService jwtTokenService, UserProfileMapper profileMapper) {
        this.jwtTokenService = jwtTokenService;
        this.profileMapper = profileMapper;
    }

    public AuthTokenResponse create(IdentityUser user) {
        IssuedToken token = jwtTokenService.issue(user.getId(), user.getType() == null ? null : user.getType().name());
        return AuthTokenResponse.bearer(token.value(), token.expiresAt(), profileMapper.toResponse(user));
    }
}
