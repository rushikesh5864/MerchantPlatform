package com.merchantplatform.identity.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.repository.IdentityUserRoleRepository;
import com.merchantplatform.security.AuthenticatedUser;

/**
 * Loads the caller's status, global roles and permissions on every authenticated request.
 */
@Service
public class UserAuthorityService {

    private static final String ROLE_PREFIX = "ROLE_";

    private final IdentityUserRepository userRepository;
    private final IdentityUserRoleRepository userRoleRepository;

    public UserAuthorityService(IdentityUserRepository userRepository, IdentityUserRoleRepository userRoleRepository) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    /**
     * @throws BadCredentialsException if the user no longer exists
     * @throws DisabledException       if the user is not ACTIVE
     */
    @Transactional(readOnly = true)
    public AuthenticatedUser loadActiveUser(Long userId) {
        IdentityUser user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Unknown user"));
        if (!user.isActive()) {
            throw new DisabledException("Account is not active");
        }
        Set<String> roles = new LinkedHashSet<>(userRoleRepository.findActiveRoleCodes(userId));
        List<GrantedAuthority> authorities = new ArrayList<>();
        roles.forEach(role -> authorities.add(new SimpleGrantedAuthority(ROLE_PREFIX + role)));
        userRoleRepository.findActivePermissionCodes(userId)
                .forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        String type = user.getType() == null ? null : user.getType().name();
        return new AuthenticatedUser(user.getId(), type, Set.copyOf(roles), List.copyOf(authorities));
    }

    @Transactional(readOnly = true)
    public List<String> activeRoleCodes(Long userId) {
        return userRoleRepository.findActiveRoleCodes(userId);
    }
}
