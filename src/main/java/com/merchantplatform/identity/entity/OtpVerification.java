package com.merchantplatform.identity.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;

import com.merchantplatform.identity.enums.OtpPurpose;

/**
 * Maps {@code app.identity_otp_verifications}. Only an HMAC of the code is stored, never the code.
 */
@Entity
@Table(name = "identity_otp_verifications")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OtpVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "identity_otp_verifications_seq")
    @SequenceGenerator(name = "identity_otp_verifications_seq", sequenceName = "identity_otp_verifications_id_seq",
            allocationSize = 1)
    private Long id;

    @Column(name = "mobile_number", nullable = false, length = 20)
    private String mobileNumber;

    @Column(name = "otp_hash", nullable = false, length = 255)
    private String otpHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "purpose", nullable = false, length = 50)
    private OtpPurpose purpose;

    @Column(name = "expires_at", nullable = false, columnDefinition = "timestamptz")
    private Instant expiresAt;

    @Column(name = "verified_at", columnDefinition = "timestamptz")
    private Instant verifiedAt;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public static OtpVerification issue(String mobileNumber, String otpHash, OtpPurpose purpose, Instant expiresAt) {
        OtpVerification otp = new OtpVerification();
        otp.mobileNumber = mobileNumber;
        otp.otpHash = otpHash;
        otp.purpose = purpose;
        otp.expiresAt = expiresAt;
        otp.attemptCount = 0;
        return otp;
    }

    public void recordAttempt() {
        attemptCount++;
    }

    public void markVerified(Instant at) {
        verifiedAt = at;
    }
}
