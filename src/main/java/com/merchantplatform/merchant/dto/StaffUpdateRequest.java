package com.merchantplatform.merchant.dto;

import jakarta.validation.constraints.Pattern;

/**
 * Partial update of a staff membership by the owner. {@code null} fields are left unchanged.
 * <p>
 * Access can only be removed here ({@code INACTIVE}). To give access again, the owner adds the person again,
 * which creates a new PENDING invitation the person must accept: nobody becomes staff without consenting.
 *
 * @param role   MERCHANT_MANAGER or MERCHANT_CASHIER
 * @param status INACTIVE: remove access, or cancel a pending invitation
 */
public record StaffUpdateRequest(
       // @Pattern(regexp = "^(MERCHANT_MANAGER|MERCHANT_CASHIER)$", message = "must be MERCHANT_MANAGER or MERCHANT_CASHIER")
        //String role,
        //@Pattern(regexp = "^INACTIVE$", message = "must be INACTIVE")
        String status) {
}
