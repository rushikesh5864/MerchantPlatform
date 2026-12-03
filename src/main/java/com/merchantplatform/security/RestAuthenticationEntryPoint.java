package com.merchantplatform.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * 401 for a missing, invalid or expired token, or a token whose user is no longer active.
 */
@Slf4j
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException exception) throws IOException {
        String message;
        if (exception instanceof DisabledException) {
            message = "Account is not active";
        } else if (exception instanceof InvalidBearerTokenException) {
            message = "Invalid or expired access token";
        } else {
            message = "Authentication is required";
        }
        log.warn("Unauthenticated request to {}: {}", request.getRequestURI(), exception.getClass().getSimpleName());
        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        SecurityErrorWriter.write(response, HttpServletResponse.SC_UNAUTHORIZED, message);
    }
}
