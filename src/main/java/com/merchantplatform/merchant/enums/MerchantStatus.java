package com.merchantplatform.merchant.enums;

/**
 * Values written to {@code merchants.status} (schema default PENDING).
 * <pre>
 * PENDING ──approve──▶ ACTIVE ──suspend──▶ SUSPENDED ──reactivate──▶ ACTIVE
 *    └────reject────▶ REJECTED
 * </pre>
 */
public enum MerchantStatus {
    PENDING,
    ACTIVE,
    SUSPENDED,
    REJECTED,
    INACTIVE;

    public boolean canMoveTo(MerchantStatus target) {
        return switch (this) {
            case PENDING -> target == ACTIVE || target == REJECTED;
            case ACTIVE -> target == SUSPENDED;
            case SUSPENDED -> target == ACTIVE;
            case REJECTED -> false;
            case INACTIVE -> false;
        };
    }
}
