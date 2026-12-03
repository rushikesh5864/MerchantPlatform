package com.merchantplatform.identity.repository;

import java.time.Instant;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.merchantplatform.identity.entity.OtpVerification;
import com.merchantplatform.identity.enums.OtpPurpose;

public interface OtpVerificationRepository extends JpaRepository<OtpVerification, Long> {

    /**
     * Latest unused OTP for this mobile and purpose, locked {@code FOR UPDATE} so parallel guesses are
     * counted one after another and cannot exceed the attempt limit.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OtpVerification> findFirstByMobileNumberAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDescIdDesc(
            String mobileNumber, OtpPurpose purpose);

    long countByMobileNumberAndCreatedAtAfter(String mobileNumber, Instant since);
}
