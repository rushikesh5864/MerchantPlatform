package com.merchantplatform.identity;

import java.util.List;

/**
 * Role codes stored in {@code identity_roles.code} (seeded by database/seed/001_identity_roles_permissions.sql).
 * <p>
 * Global roles are granted through {@code identity_user_roles}. Merchant roles are recorded per merchant in
 * {@code merchant_staff.role} (Phase 3) and are never granted globally.
 */
public final class RoleCodes {

    public static final String PLATFORM_ADMIN = "PLATFORM_ADMIN";
    public static final String CUSTOMER = "CUSTOMER";
    public static final String MERCHANT_USER = "MERCHANT_STAFF";

    public static final String MERCHANT_OWNER = "MERCHANT_OWNER";
    public static final String MERCHANT_MANAGER = "MERCHANT_MANAGER";
    public static final String MERCHANT_CASHIER = "MERCHANT_CASHIER";

    /** Every role the application expects to find; startup fails if one is missing. */
    public static final List<String> REQUIRED = List.of(
            PLATFORM_ADMIN, CUSTOMER, MERCHANT_USER, MERCHANT_OWNER, MERCHANT_MANAGER, MERCHANT_CASHIER);

    private RoleCodes() {
    }
}
