package com.merchantplatform.common.util;

import java.util.regex.Pattern;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Client IP address and user agent of the current HTTP request, for audit records.
 * Both are {@code null} outside a request (startup tasks, tests).
 */
public record RequestMetadata(String ipAddress, String userAgent) {

    private static final int MAX_USER_AGENT_LENGTH = 500;
    /** Only plain IPv4/IPv6 text is passed to PostgreSQL's inet type; anything else is dropped. */
    private static final Pattern IP_ADDRESS = Pattern.compile("^[0-9A-Fa-f:.]{2,45}$");

    public static RequestMetadata current() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return new RequestMetadata(null, null);
        }
        HttpServletRequest request = servletAttributes.getRequest();
        return new RequestMetadata(sanitizeIp(request.getRemoteAddr()), truncate(request.getHeader("User-Agent")));
    }

    static String sanitizeIp(String remoteAddress) {
        if (remoteAddress == null) {
            return null;
        }
        String address = remoteAddress;
        int zoneIndex = address.indexOf('%');
        if (zoneIndex >= 0) {
            address = address.substring(0, zoneIndex);
        }
        return IP_ADDRESS.matcher(address).matches() ? address : null;
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= MAX_USER_AGENT_LENGTH ? value : value.substring(0, MAX_USER_AGENT_LENGTH);
    }
}
