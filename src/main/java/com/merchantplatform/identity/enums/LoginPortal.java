package com.merchantplatform.identity.enums;

/**
 * Which application the user is signing in to. The credentials check is identical; each portal then
 * requires the matching access, so a cashier cannot sign in to the merchant-owner portal and so on.
 */
public enum LoginPortal {
    /** Generic login: any active account. */
    ANY("any"),
    /** Requires the CUSTOMER role. */
    CUSTOMER("customer"),
    /** Requires an ACTIVE owner membership (merchant may still be PENDING approval). */
    MERCHANT("merchant"),
    /** Requires an ACTIVE manager or cashier membership. */
    STAFF("staff");

    private final String label;

    LoginPortal(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
