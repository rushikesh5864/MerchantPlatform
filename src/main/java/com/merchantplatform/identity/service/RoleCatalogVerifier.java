package com.merchantplatform.identity.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.identity.entity.IdentityRole;
import com.merchantplatform.identity.repository.IdentityRoleRepository;

/**
 * Fails startup when the seeded roles are missing, instead of failing later on the first registration.
 * The application never inserts reference data itself: run database/seed/001_identity_roles_permissions.sql.
 */
@Slf4j
@Component
@Order(1)
public class RoleCatalogVerifier implements ApplicationRunner {

    private final IdentityRoleRepository roleRepository;

    public RoleCatalogVerifier(IdentityRoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public void run(ApplicationArguments args) {
        List<IdentityRole> roles = roleRepository.findByCodeIn(RoleCodes.REQUIRED);
        Set<String> active = new HashSet<>();
        roles.stream().filter(role -> role.getStatus() == RecordStatus.ACTIVE).forEach(role -> active.add(role.getCode()));
        List<String> missing = RoleCodes.REQUIRED.stream().filter(code -> !active.contains(code)).toList();
        if (!missing.isEmpty()) {
            throw new IllegalStateException("Missing or inactive roles " + missing
                    + ". Run database/seed/001_identity_roles_permissions.sql against the database first.");
        }
        log.info("Role catalogue verified ({} roles)", RoleCodes.REQUIRED.size());
    }
}
