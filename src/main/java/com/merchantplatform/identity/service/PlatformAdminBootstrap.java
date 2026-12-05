package com.merchantplatform.identity.service;

import java.util.regex.Pattern;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.audit.AuditAction;
import com.merchantplatform.audit.service.AuditService;
import com.merchantplatform.audit.service.AuditService.AuditEntry;
import com.merchantplatform.common.util.LogMasking;
import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.identity.config.AdminBootstrapProperties;
import com.merchantplatform.identity.dto.ValidationPatterns;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.repository.IdentityUserRoleRepository;

/**
 * Creates the first platform administrator when ADMIN_BOOTSTRAP_MOBILE and ADMIN_BOOTSTRAP_PASSWORD are set
 * and no administrator exists yet. Does nothing otherwise. A password cannot be hashed safely in a SQL seed
 * script, which is why this one record is created by the application.
 */
@Slf4j
@Component
@Order(2)
public class PlatformAdminBootstrap implements ApplicationRunner {

    private static final Pattern PASSWORD = Pattern.compile(ValidationPatterns.PASSWORD);

    private final AdminBootstrapProperties properties;
    private final IdentityUserRepository userRepository;
    private final IdentityUserRoleRepository userRoleRepository;
    private final RoleAssignmentService roleAssignmentService;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public PlatformAdminBootstrap(AdminBootstrapProperties properties, IdentityUserRepository userRepository,
                                  IdentityUserRoleRepository userRoleRepository,
                                  RoleAssignmentService roleAssignmentService,
                                  MobileNumberNormalizer mobileNumberNormalizer, PasswordEncoder passwordEncoder,
                                  AuditService auditService) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleAssignmentService = roleAssignmentService;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isConfigured()) {
            return;
        }
        if (userRoleRepository.countUsersWithRole(RoleCodes.PLATFORM_ADMIN) > 0) {
            log.info("Platform administrator already exists; ADMIN_BOOTSTRAP_* settings ignored (remove them)");
            return;
        }
        if (!PASSWORD.matcher(properties.password()).matches()) {
            throw new IllegalStateException("ADMIN_BOOTSTRAP_PASSWORD " + ValidationPatterns.PASSWORD_MESSAGE);
        }
        String mobile = mobileNumberNormalizer.normalize(properties.mobile());
        if (userRepository.existsByMobileNumber(mobile)) {
            log.warn("Admin bootstrap skipped: {} is already registered as another user", LogMasking.maskMobile(mobile));
            return;
        }
        String firstName = properties.firstName() == null || properties.firstName().isBlank()
                ? "Platform Admin" : properties.firstName().strip();
        IdentityUser admin = userRepository.saveAndFlush(IdentityUser.create(mobile, firstName, null, null,
                passwordEncoder.encode(properties.password()), UserType.ADMIN, UserStatus.ACTIVE
                ));
        roleAssignmentService.grant(admin.getId(), RoleCodes.PLATFORM_ADMIN);
        auditService.record(AuditEntry.of(admin.getId(), AuditAction.ADMIN_BOOTSTRAPPED, AuditAction.ENTITY_USER, admin.getId()));
        log.warn("Platform administrator created for {}. Remove ADMIN_BOOTSTRAP_* settings now.", LogMasking.maskMobile(mobile));
    }
}
