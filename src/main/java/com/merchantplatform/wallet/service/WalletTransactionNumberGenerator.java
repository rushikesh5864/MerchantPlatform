package com.merchantplatform.wallet.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class WalletTransactionNumberGenerator {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS").withZone(ZoneOffset.UTC);

    private WalletTransactionNumberGenerator() {
    }

    public static String generate(Long merchantId, Long customerUserId) {
        return "WLT-" + merchantId + "-" + customerUserId + "-"
                + TIMESTAMP_FORMATTER.format(Instant.now()) ;
    }
}
