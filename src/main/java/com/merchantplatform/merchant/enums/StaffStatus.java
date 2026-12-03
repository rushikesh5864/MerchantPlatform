package com.merchantplatform.merchant.enums;

/**
 * Values written to {@code merchant_staff.status}.
 * <ul>
 *   <li>PENDING – added by the owner; waiting for the person to activate their login or accept</li>
 *   <li>ACTIVE – may act for the merchant according to the role</li>
 *   <li>INACTIVE – removed or suspended by the owner (row kept for payment attribution history)</li>
 *   <li>DECLINED – the person declined the invitation</li>
 * </ul>
 */
public enum StaffStatus {
    PENDING,
    ACTIVE,
    INACTIVE,
    DECLINED
}
