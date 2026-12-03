package com.merchantplatform.audit;

/**
 * Values written to {@code audit_logs.action} and {@code audit_logs.entity_type}.
 */
public final class AuditAction {

    // Identity
    public static final String USER_REGISTERED = "USER_REGISTERED";
    public static final String LOGIN_SUCCEEDED = "LOGIN_SUCCEEDED";
    public static final String LOGIN_FAILED = "LOGIN_FAILED";
    public static final String LOGIN_REJECTED_INACTIVE = "LOGIN_REJECTED_INACTIVE";
    public static final String LOGIN_REJECTED_PORTAL = "LOGIN_REJECTED_PORTAL";
    public static final String LOGOUT = "LOGOUT";
    public static final String PROFILE_UPDATED = "PROFILE_UPDATED";
    public static final String PASSWORD_CHANGED = "PASSWORD_CHANGED";
    public static final String PASSWORD_RESET = "PASSWORD_RESET";
    public static final String ADMIN_BOOTSTRAPPED = "ADMIN_BOOTSTRAPPED";

    // Merchant
    public static final String MERCHANT_REGISTERED = "MERCHANT_REGISTERED";
    public static final String MERCHANT_STATUS_CHANGED = "MERCHANT_STATUS_CHANGED";

    // Staff
    public static final String STAFF_ADDED = "STAFF_ADDED";
    public static final String STAFF_UPDATED = "STAFF_UPDATED";
    public static final String STAFF_ACTIVATED = "STAFF_ACTIVATED";
    public static final String STAFF_INVITATION_ACCEPTED = "STAFF_INVITATION_ACCEPTED";
    public static final String STAFF_INVITATION_DECLINED = "STAFF_INVITATION_DECLINED";

    // Entity types
    public static final String ENTITY_USER = "IDENTITY_USER";
    public static final String ENTITY_MERCHANT = "MERCHANT";
    public static final String ENTITY_MERCHANT_STAFF = "MERCHANT_STAFF";

    private AuditAction() {
    }
}
