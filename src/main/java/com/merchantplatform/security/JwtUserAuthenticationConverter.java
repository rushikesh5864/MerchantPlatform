package com.merchantplatform.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import com.merchantplatform.identity.service.UserAuthorityService;

/**
 * Turns a validated JWT (signature, expiry and issuer already checked) into an authentication whose
 * principal is an {@link AuthenticatedUser} loaded from the database. Inactive or deleted users are rejected
 * here, so their outstanding tokens stop working immediately.
 * <p>
 * Deliberately not a Spring bean: Spring Boot registers {@code Converter} beans with the MVC conversion service.
 */
public class JwtUserAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserAuthorityService userAuthorityService;

    public JwtUserAuthenticationConverter(UserAuthorityService userAuthorityService) {
        this.userAuthorityService = userAuthorityService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        long userId;
        try {
            userId = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException ex) {
            throw new BadCredentialsException("Invalid token subject");
        }
        AuthenticatedUser user = userAuthorityService.loadActiveUser(userId);
        return UsernamePasswordAuthenticationToken.authenticated(user, jwt, user.authorities());
    }
}
