package com.merchantplatform.identity.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ServiceUnavailableException;
import com.merchantplatform.common.exception.TooManyRequestsException;
import com.merchantplatform.common.util.LogMasking;
import com.merchantplatform.identity.config.OtpProperties;
import com.merchantplatform.identity.entity.OtpVerification;
import com.merchantplatform.identity.enums.OtpPurpose;
import com.merchantplatform.identity.repository.OtpVerificationRepository;

/**
 * Issues and verifies one-time passwords stored in {@code identity_otp_verifications}.
 * Codes are never stored or logged; only their HMAC is kept.
 */
@Slf4j
@Service
public class OtpService {

    public static final String INVALID_OTP = "Invalid or expired OTP";

    private final OtpVerificationRepository repository;
    private final OtpHasher hasher;
    private final OtpProperties properties;
    private final Clock clock;
    private final TransactionTemplate independentTransaction;
    private final SecureRandom random = new SecureRandom();

    public OtpService(OtpVerificationRepository repository, OtpHasher hasher, OtpProperties properties, Clock clock,
                      PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.hasher = hasher;
        this.properties = properties;
        this.clock = clock;
        this.independentTransaction = new TransactionTemplate(transactionManager);
        this.independentTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        if (properties.delivery() == OtpProperties.Delivery.DEV_RESPONSE) {
            log.warn("OTP delivery is DEV_RESPONSE: OTP codes are returned in API responses. Never use this in production.");
        }
        if (properties.fixedCode() != null) {
            log.warn("OTP fixed code is ON: every OTP is the same configured code. Local development only.");
        }
    }

    /**
     * Creates a new OTP. Older unused codes for the same mobile and purpose stop working, because only the
     * latest one is ever checked.
     */
    @Transactional
    public IssuedOtp issue(String mobileNumber, OtpPurpose purpose) {
        if (properties.delivery() == OtpProperties.Delivery.DISABLED) {
            throw new ServiceUnavailableException("OTP delivery is not configured");
        }
        Instant now = clock.instant();
        long recent = repository.countByMobileNumberAndCreatedAtAfter(mobileNumber, now.minus(Duration.ofHours(1)));
        if (recent >= properties.maxRequestsPerHour()) {
            throw new TooManyRequestsException("Too many OTP requests. Try again later");
        }
        String code = generateCode();
        Instant expiresAt = now.plus(properties.ttl());
        repository.save(OtpVerification.issue(mobileNumber, hasher.hash(purpose, mobileNumber, code), purpose, expiresAt));
        log.info("OTP issued for {} purpose {}", LogMasking.maskMobile(mobileNumber), purpose);
        String exposedCode = properties.delivery() == OtpProperties.Delivery.DEV_RESPONSE ? code : null;
        return new IssuedOtp(exposedCode, expiresAt);
    }

    /**
     * Verifies and consumes the latest OTP. The attempt counter is committed in its own transaction, so
     * failed guesses are counted even though the caller's transaction rolls back.
     *
     * @throws BusinessValidationException if the code is wrong, expired, used up or absent
     */
    public void verifyOrThrow(String mobileNumber, OtpPurpose purpose, String code) {
        Boolean valid = independentTransaction.execute(status -> verify(mobileNumber, purpose, code));
        if (!Boolean.TRUE.equals(valid)) {
            log.warn("OTP verification failed for {} purpose {}", LogMasking.maskMobile(mobileNumber), purpose);
            throw new BusinessValidationException(INVALID_OTP);
        }
    }

    private boolean verify(String mobileNumber, OtpPurpose purpose, String code) {
        Optional<OtpVerification> latest = repository
                .findFirstByMobileNumberAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDescIdDesc(mobileNumber, purpose);
        if (latest.isEmpty()) {
            return false;
        }
        OtpVerification otp = latest.get();
        Instant now = clock.instant();
        if (!otp.getExpiresAt().isAfter(now) || otp.getAttemptCount() >= properties.maxAttempts()) {
            return false;
        }
        otp.recordAttempt();
        if (code == null || !hasher.matches(purpose, mobileNumber, code, otp.getOtpHash())) {
            return false;
        }
        otp.markVerified(now);
        return true;
    }

    public Duration validity() {
        return properties.ttl();
    }

    private String generateCode() {
        if (properties.fixedCode() != null) {
            return properties.fixedCode();
        }
        StringBuilder code = new StringBuilder(properties.length());
        for (int i = 0; i < properties.length(); i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }

    /**
     * @param devCode the code itself only when delivery is DEV_RESPONSE; otherwise {@code null}
     */
    public record IssuedOtp(String devCode, Instant expiresAt) {
    }
}
