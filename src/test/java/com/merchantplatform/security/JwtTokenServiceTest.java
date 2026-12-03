package com.merchantplatform.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import com.merchantplatform.config.SecurityConfig;

class JwtTokenServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString("unit-test-jwt-secret-key-0123456789abcdef".getBytes());

    private final SecurityConfig securityConfig = new SecurityConfig();
    private final SecurityProperties properties = properties(SECRET, "merchant-platform");
    private final SecretKey key = securityConfig.jwtSigningKey(properties);
    private final JwtDecoder decoder = securityConfig.jwtDecoder(key, properties);

    @Test
    void issuedTokenCarriesOnlyIdentifiersAndValidates() {
        JwtTokenService service = new JwtTokenService(securityConfig.jwtEncoder(key), properties, Clock.systemUTC());

        JwtTokenService.IssuedToken token = service.issue(42L, "CUSTOMER");
        Jwt jwt = decoder.decode(token.value());

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString(JwtTokenService.CLAIM_USER_TYPE)).isEqualTo("CUSTOMER");
        assertThat(jwt.getClaims()).containsOnlyKeys("iss", "sub", "iat", "exp", "jti", JwtTokenService.CLAIM_USER_TYPE);
        assertThat(token.expiresAt()).isAfter(Instant.now().plus(Duration.ofMinutes(29)));
    }

    @Test
    void expiredTokenIsRejected() {
        Clock twoHoursAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(2)), ZoneOffset.UTC);
        JwtTokenService service = new JwtTokenService(securityConfig.jwtEncoder(key), properties, twoHoursAgo);

        String token = service.issue(42L, "CUSTOMER").value();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtTokenService service = new JwtTokenService(securityConfig.jwtEncoder(key), properties, Clock.systemUTC());
        String token = service.issue(42L, "CUSTOMER").value();
        String[] parts = token.split("\\.");
        String forgedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"1\",\"iss\":\"merchant-platform\",\"exp\":9999999999}".getBytes());

        assertThatThrownBy(() -> decoder.decode(parts[0] + "." + forgedPayload + "." + parts[2]))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromAnotherIssuerIsRejected() {
        SecurityProperties other = properties(SECRET, "someone-else");
        JwtTokenService service = new JwtTokenService(securityConfig.jwtEncoder(key), other, Clock.systemUTC());

        String token = service.issue(42L, "CUSTOMER").value();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void shortOrMissingSecretFailsFast() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[16]);

        assertThatThrownBy(() -> securityConfig.jwtSigningKey(properties(shortSecret, "x")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> securityConfig.jwtSigningKey(properties("", "x")))
                .isInstanceOf(IllegalStateException.class);
    }

    private static SecurityProperties properties(String secret, String issuer) {
        return new SecurityProperties(4,
                new SecurityProperties.Jwt(secret, Duration.ofMinutes(30), issuer),
                new SecurityProperties.Cors(List.of()),
                new SecurityProperties.Login(5, Duration.ofMinutes(15)));
    }
}
