package com.merchantplatform.security;

import java.util.Collection;
import java.util.Set;

import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.GrantedAuthority;

/**
 * The authenticated caller, rebuilt from the database on every request (not from token claims),
 * so a deactivated account or a removed role takes effect immediately.
 *
 * @param userId      {@code identity_users.id}
 * @param userType    {@code identity_users.type} (informational; never used for authorization)
 * @param roles       codes of the user's active global roles
 * @param authorities {@code ROLE_<code>} for each role plus each permission code
 */
public record AuthenticatedUser(
        Long userId,
        String userType,
        Set<String> roles,
        Collection<? extends GrantedAuthority> authorities) implements AuthenticatedPrincipal {

    @Override
    public String getName() {
        return String.valueOf(userId);
    }

    public boolean hasRole(String roleCode) {
        return roles.contains(roleCode);
    }
}
