package com.merchantplatform.identity.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.merchantplatform.identity.config.OtpProperties;
import com.merchantplatform.identity.enums.OtpPurpose;

/**
 * HMAC-SHA256 of (purpose, mobile, code) with a server-side pepper. Binding the purpose and mobile number
 * means a code can only ever verify for the request it was issued for. Comparison is constant-time.
 */
@Component
public class OtpHasher {

    private static final String ALGORITHM = "HmacSHA256";
    private static final int MIN_PEPPER_BYTES = 32;

    private final SecretKeySpec key;

    public OtpHasher(OtpProperties properties) {
        String pepper = properties.pepper();
        if (pepper == null || pepper.isBlank()) {
            throw new IllegalStateException("OTP_PEPPER is not set");
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(pepper.strip());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("OTP_PEPPER must be Base64-encoded", ex);
        }
        if (bytes.length < MIN_PEPPER_BYTES) {
            throw new IllegalStateException("OTP_PEPPER must decode to at least " + MIN_PEPPER_BYTES + " bytes");
        }
        this.key = new SecretKeySpec(bytes, ALGORITHM);
    }

    public String hash(OtpPurpose purpose, String mobileNumber, String code) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] digest = mac.doFinal((purpose.name() + "|" + mobileNumber + "|" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("HmacSHA256 is unavailable", ex);
        }
    }

    public boolean matches(OtpPurpose purpose, String mobileNumber, String code, String storedHash) {
        byte[] expected = storedHash.getBytes(StandardCharsets.US_ASCII);
        byte[] actual = hash(purpose, mobileNumber, code).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }
}
