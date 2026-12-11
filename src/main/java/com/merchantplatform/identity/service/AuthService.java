package com.merchantplatform.identity.service;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.audit.AuditAction;
import com.merchantplatform.audit.service.AuditService;
import com.merchantplatform.audit.service.AuditService.AuditEntry;
import com.merchantplatform.common.exception.AccountInactiveException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.InvalidCredentialsException;
import com.merchantplatform.common.exception.TooManyRequestsException;
import com.merchantplatform.common.exception.UnauthorizedAccessException;
import com.merchantplatform.common.util.LogMasking;
import com.merchantplatform.customer.service.CustomerProfileService;
import com.merchantplatform.customer.repository.CustomerFamilyInvitationRepository;
import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.identity.dto.AuthTokenResponse;
import com.merchantplatform.identity.dto.CustomerRegistrationRequest;
import com.merchantplatform.identity.dto.LoginRequest;
import com.merchantplatform.identity.dto.OtpRequest;
import com.merchantplatform.identity.dto.OtpRequestResponse;
import com.merchantplatform.identity.dto.ResetPasswordRequest;
import com.merchantplatform.identity.dto.StaffLoginRequest;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.LoginPortal;
import com.merchantplatform.identity.enums.OtpPurpose;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.merchant.service.MerchantMembershipService;
import com.merchantplatform.security.LoginAttemptLimiter;

/**
 * Customer registration, login for every portal, logout, OTP requests and password reset.
 * Merchant registration and staff management live in the merchant module and reuse the same building blocks.
 */
@Slf4j
@Service
public class AuthService {

    private final IdentityUserRepository userRepository;
    private final RoleAssignmentService roleAssignmentService;
    private final CustomerProfileService customerProfileService;
    private final CustomerFamilyInvitationRepository familyInvitationRepository;
    private final MerchantMembershipService membershipService;
    private final UserAuthorityService userAuthorityService;
    private final OtpService otpService;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final AuthSessionFactory sessionFactory;
    private final AuditService auditService;
    private final Clock clock;
    /** Compared against when the mobile number is unknown, so both paths take the same BCrypt time. */
    private final String timingDummyHash;

    public AuthService(IdentityUserRepository userRepository, RoleAssignmentService roleAssignmentService,
                       CustomerProfileService customerProfileService, MerchantMembershipService membershipService,
                       CustomerFamilyInvitationRepository familyInvitationRepository,
                       UserAuthorityService userAuthorityService, OtpService otpService, PasswordEncoder passwordEncoder,
                       LoginAttemptLimiter loginAttemptLimiter, MobileNumberNormalizer mobileNumberNormalizer,
                       AuthSessionFactory sessionFactory, AuditService auditService, Clock clock) {
        this.userRepository = userRepository;
        this.roleAssignmentService = roleAssignmentService;
        this.customerProfileService = customerProfileService;
        this.familyInvitationRepository = familyInvitationRepository;
        this.membershipService = membershipService;
        this.userAuthorityService = userAuthorityService;
        this.otpService = otpService;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptLimiter = loginAttemptLimiter;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.sessionFactory = sessionFactory;
        this.auditService = auditService;
        this.clock = clock;
        this.timingDummyHash = passwordEncoder.encode("timing-equalisation-only");
    }

    /**
     * <ul>
     *   <li>REGISTER (customers and merchant owners): refused with 409 if the number is already registered.</li>
     *   <li>RESET_PASSWORD: same answer either way; an OTP is only created for registered numbers.</li>
     * </ul>
     */
    @Transactional
    public OtpRequestResponse requestOtp(OtpRequest request) {
        String mobile = mobileNumberNormalizer.normalize(request.mobileNumber());
        Optional<IdentityUser> existing = userRepository.findByMobileNumber(mobile);
        boolean eligible = switch (request.purpose()) {
            case REGISTER -> {
                if (existing.isPresent()) {
                    throw new DuplicateResourceException("Mobile number is already registered");
                }
                yield true;
            }
            case RESET_PASSWORD -> existing.isPresent();
        };
        if (!eligible) {
            return new OtpRequestResponse(otpService.validity().toSeconds(), null);
        }
        OtpService.IssuedOtp issued = otpService.issue(mobile, request.purpose());
        long seconds = Math.max(0, Duration.between(clock.instant(), issued.expiresAt()).toSeconds());
        return new OtpRequestResponse(seconds, issued.devCode());
    }

    @Transactional
    public AuthTokenResponse registerCustomer(CustomerRegistrationRequest request) {
        String mobile = mobileNumberNormalizer.normalize(request.mobileNumber());
        String email = normalizeEmail(request.email());
        ensureMobileAndEmailAvailable(mobile, email);
       // otpService.verifyOrThrow(mobile, OtpPurpose.REGISTER, request.otp());

        IdentityUser user = IdentityUser.create(mobile, request.firstName().strip(), blankToNull(request.lastName()), email,
                passwordEncoder.encode(request.password()), UserType.CUSTOMER, UserStatus.ACTIVE);
        user.setLastLoginAt(clock.instant());
        user = userRepository.saveAndFlush(user);
        roleAssignmentService.grant(user.getId(), RoleCodes.CUSTOMER);
        customerProfileService.createForUser(user.getId(), user.fullName(), blankToNull(request.area()),
                blankToNull(request.pincode()), request.gender(), request.dob());
        familyInvitationRepository.associatePendingInvitations(mobile, user.getId(), clock.instant());
        auditService.record(AuditEntry.of(user.getId(), AuditAction.USER_REGISTERED, AuditAction.ENTITY_USER, user.getId()));
        log.info("Customer registered: user {} ({})", user.getId(), LogMasking.maskMobile(mobile));
        return sessionFactory.create(user);
    }

    /**
     * Checks credentials, account status and portal access, in that order. Every failure before the portal
     * check is indistinguishable from a wrong password, apart from a correct password on an inactive account.
     */
    @Transactional
    public AuthTokenResponse login(LoginRequest request, LoginPortal portal) {
        return login(request.mobileNumber(), request.password(), portal);
    }

    @Transactional
    public AuthTokenResponse loginStaff(StaffLoginRequest request) {
        return login(request.mobileNumber(), request.pin(), LoginPortal.STAFF);
    }

    private AuthTokenResponse login(String mobileNumber, String credential, LoginPortal portal) {
        String mobile = mobileNumberNormalizer.normalize(mobileNumber);
        if (loginAttemptLimiter.isBlocked(mobile)) {
            throw new TooManyRequestsException("Too many failed login attempts. Try again later");
        }
        Optional<IdentityUser> found = userRepository.findByMobileNumber(mobile);
        if (found.isEmpty() || found.get().getPasswordHash() == null) {
            passwordEncoder.matches(credential, timingDummyHash);
            loginAttemptLimiter.recordFailure(mobile);
            log.warn("Login failed for {}", LogMasking.maskMobile(mobile));
            throw new InvalidCredentialsException();
        }
        IdentityUser user = found.get();
        if (!passwordEncoder.matches(credential, user.getPasswordHash())) {
            loginAttemptLimiter.recordFailure(mobile);
            auditService.recordIndependently(
                    AuditEntry.of(user.getId(), AuditAction.LOGIN_FAILED, AuditAction.ENTITY_USER, user.getId()));
            log.warn("Login failed for user {}", user.getId());
            throw new InvalidCredentialsException();
        }
        loginAttemptLimiter.reset(mobile);
        if (!user.isActive()) {
            auditService.recordIndependently(
                    AuditEntry.of(user.getId(), AuditAction.LOGIN_REJECTED_INACTIVE, AuditAction.ENTITY_USER, user.getId()));
            log.warn("Login rejected for inactive user {}", user.getId());
            throw new AccountInactiveException();
        }
        if (!hasPortalAccess(user.getId(), portal)) {
            auditService.recordIndependently(new AuditEntry(user.getId(), null, AuditAction.LOGIN_REJECTED_PORTAL,
                    AuditAction.ENTITY_USER, user.getId(), null, "{\"portal\":\"" + portal.name() + "\"}"));
            log.warn("Login rejected for user {}: no access to the {} portal", user.getId(), portal.label());
            throw new UnauthorizedAccessException("This account does not have access to the " + portal.label() + " portal");
        }
        user.setLastLoginAt(clock.instant());
        auditService.record(new AuditEntry(user.getId(), null, AuditAction.LOGIN_SUCCEEDED, AuditAction.ENTITY_USER,
                user.getId(), null, "{\"portal\":\"" + portal.name() + "\"}"));
        log.info("Login succeeded for user {} ({} portal)", user.getId(), portal.label());
        return sessionFactory.create(user);
    }

    /**
     * Tokens are stateless and cannot be revoked server-side (no token table in the schema): the client
     * discards the token and it expires after its short lifetime. The logout is audited.
     */
    @Transactional
    public void logout(Long userId) {
        auditService.record(AuditEntry.of(userId, AuditAction.LOGOUT, AuditAction.ENTITY_USER, userId));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String mobile = mobileNumberNormalizer.normalize(request.mobileNumber());
        otpService.verifyOrThrow(mobile, OtpPurpose.RESET_PASSWORD, request.otp());
        IdentityUser user = userRepository.findByMobileNumber(mobile)
                .orElseThrow(() -> new InvalidCredentialsException(OtpService.INVALID_OTP));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        loginAttemptLimiter.reset(mobile);
        auditService.record(AuditEntry.of(user.getId(), AuditAction.PASSWORD_RESET, AuditAction.ENTITY_USER, user.getId()));
        log.info("Password reset for user {}", user.getId());
    }

    /** Used by customer and merchant-owner registration. */
    @Transactional(readOnly = true)
    public void ensureMobileAndEmailAvailable(String normalizedMobile, String normalizedEmail) {
        if (userRepository.existsByMobileNumber(normalizedMobile)) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }
        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("Email is already registered");
        }
    }

    private boolean hasPortalAccess(Long userId, LoginPortal portal) {
        return switch (portal) {
            case ANY -> true;
            case CUSTOMER -> userAuthorityService.activeRoleCodes(userId).contains(RoleCodes.CUSTOMER);
            case MERCHANT -> membershipService.isActiveOwner(userId);
            case STAFF -> membershipService.isActiveStaff(userId);
        };
    }

    public static String normalizeEmail(String email) {
        String value = blankToNull(email);
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    public static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String stripped = value.strip();
        return stripped.isEmpty() ? null : stripped;
    }
}
