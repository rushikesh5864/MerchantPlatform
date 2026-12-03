package com.merchantplatform.identity.service;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.identity.config.PhoneProperties;

/**
 * Normalises mobile numbers to E.164 ({@code +<country><number>}) so that "98765 43210", "09876543210"-style
 * input and "+91 98765-43210" all map to the same {@code identity_users.mobile_number} value.
 * <p>
 * Rules: spaces, dashes, dots and brackets are ignored; a leading {@code 00} means {@code +};
 * a number starting with {@code +} needs 8–15 digits; a number without one must be 10 digits
 * (one leading 0 is dropped) and gets the configured default country code.
 */
@Component
public class MobileNumberNormalizer {

    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\-.()]");
    private static final Pattern DIGITS = Pattern.compile("\\d+");
    private static final int LOCAL_LENGTH = 10;
    private static final int MIN_E164_DIGITS = 8;
    private static final int MAX_E164_DIGITS = 15;

    private final String defaultCountryCode;

    public MobileNumberNormalizer(PhoneProperties properties) {
        String code = properties.defaultCountryCode() == null ? "" : properties.defaultCountryCode().strip();
        if (!code.matches("\\+\\d{1,3}")) {
            throw new IllegalStateException("app.phone.default-country-code must look like +91");
        }
        this.defaultCountryCode = code;
    }

    public String normalize(String raw) {
        if (raw == null) {
            throw invalid();
        }
        String value = SEPARATORS.matcher(raw.strip()).replaceAll("");
        if (value.startsWith("00")) {
            value = "+" + value.substring(2);
        }
        if (value.startsWith("+")) {
            String digits = value.substring(1);
            if (!DIGITS.matcher(digits).matches() || digits.length() < MIN_E164_DIGITS || digits.length() > MAX_E164_DIGITS) {
                throw invalid();
            }
            return "+" + digits;
        }
        if (!DIGITS.matcher(value).matches()) {
            throw invalid();
        }
        if (value.length() == LOCAL_LENGTH + 1 && value.startsWith("0")) {
            value = value.substring(1);
        }
        if (value.length() == LOCAL_LENGTH) {
            return defaultCountryCode + value;
        }
        throw invalid();
    }

    private static BusinessValidationException invalid() {
        return new BusinessValidationException("Invalid mobile number");
    }
}
