package com.merchantplatform.identity.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.identity.entity.IdentityRole;
import com.merchantplatform.identity.entity.IdentityUserRole;
import com.merchantplatform.identity.entity.UserRoleId;
import com.merchantplatform.identity.repository.IdentityRoleRepository;
import com.merchantplatform.identity.repository.IdentityUserRoleRepository;

/**
 * Grants global roles ({@code identity_user_roles}). Always called inside the caller's transaction.
 */
@Service
public class RoleAssignmentService {

    private final IdentityRoleRepository roleRepository;
    private final IdentityUserRoleRepository userRoleRepository;

    public RoleAssignmentService(IdentityRoleRepository roleRepository, IdentityUserRoleRepository userRoleRepository) {
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
    }

    /** Idempotent: granting a role the user already has changes nothing. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void grant(Long userId, String roleCode) {
        IdentityRole role = roleRepository.findByCodeAndStatus(roleCode, RecordStatus.ACTIVE)
                .orElseThrow(() -> new IllegalStateException("Role " + roleCode + " is missing or inactive; run the seed script"));
        if (!userRoleRepository.existsById(new UserRoleId(userId, role.getId()))) {
            userRoleRepository.save(new IdentityUserRole(userId, role.getId()));
        }
    }
}
