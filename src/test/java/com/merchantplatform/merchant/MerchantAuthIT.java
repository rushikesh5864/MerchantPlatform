package com.merchantplatform.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;

/**
 * Authentication Part 2: merchant-owner registration, merchant portal login and platform-admin approval.
 */
class MerchantAuthIT extends AbstractPostgresIT {

    @Test
    @SuppressWarnings("unchecked")
    void newMerchantIsPendingWithOwnerMembershipAddressWalletAndQrCode() throws SQLException {
        String mobile = randomMobile();

        Map<String, Object> registration = signUpMerchant(mobile, "Glow Salon");

        Map<String, Object> merchant = (Map<String, Object>) registration.get("merchant");
        assertThat(merchant.get("status")).isEqualTo("PENDING");
        assertThat((String) merchant.get("merchantCode")).matches("MR[A-Z2-9]{8}");
        assertThat(merchant.get("categoryCode")).isEqualTo("SALON");
        assertThat(merchant.get("mobileNumber")).isEqualTo("+91" + mobile);
        assertThat(((Map<String, Object>) merchant.get("primaryAddress")).get("city")).isEqualTo("Pune");

        Map<String, Object> user = (Map<String, Object>) ((Map<String, Object>) registration.get("session")).get("user");
        assertThat(user.get("type")).isEqualTo("MERCHANT");
        assertThat((List<Object>) user.get("roles")).containsExactly("MERCHANT_USER");
        List<Map<String, Object>> memberships = (List<Map<String, Object>>) user.get("merchantMemberships");
        assertThat(memberships).hasSize(1);
        assertThat(memberships.get(0)).containsEntry("role", "MERCHANT_OWNER").containsEntry("status", "ACTIVE")
                .containsEntry("merchantStatus", "PENDING");

        long merchantId = merchantIdOf(registration);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_staff WHERE merchant_id = ? AND role = 'MERCHANT_OWNER' AND status = 'ACTIVE'",
                merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_addresses WHERE merchant_id = ? AND is_primary", merchantId))
                .isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_addresses WHERE merchant_id = ? "
                + "AND latitude = 18.5204303 AND longitude = 73.8567437", merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallets WHERE merchant_id = ? AND currency = 'INR' "
                + "AND total_sales = 0 AND wallet_balance = 0 AND status = 'ACTIVE'", merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.qr_merchant_qr_codes WHERE merchant_id = ? AND qr_type = 'MERCHANT' "
                + "AND status = 'ACTIVE' AND qr_code = ?", merchantId, merchant.get("merchantCode"))).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.audit_logs WHERE merchant_id = ? AND action = 'MERCHANT_REGISTERED'",
                merchantId)).isEqualTo(1);
    }

    @Test
    void ownerCanUseOnlyTheMerchantPortal() {
        String mobile = randomMobile();
        signUpMerchant(mobile, "Shine Car Wash");

        assertThat(signIn("/api/v1/auth/login/merchant", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(signIn("/api/v1/auth/login", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> customerPortal = signIn("/api/v1/auth/login/customer", mobile, PASSWORD);
        ResponseEntity<Map<String, Object>> staffPortal = signIn("/api/v1/auth/login/staff", mobile, PASSWORD);
        assertThat(customerPortal.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(message(customerPortal)).isEqualTo("This account does not have access to the customer portal");
        assertThat(staffPortal.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void customerCannotUseTheMerchantPortal() {
        String mobile = randomMobile();
        signUpCustomer(mobile, "Priya");

        assertThat(signIn("/api/v1/auth/login/customer", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(signIn("/api/v1/auth/login/merchant", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void unknownCategoryIsRejectedWithoutConsumingTheOtp() {
        String mobile = randomMobile();
        String code = otp(mobile, "REGISTER");
        Map<String, Object> business = new HashMap<>(Map.of("businessName", "Mystery", "categoryCode", "NOPE"));

        ResponseEntity<Map<String, Object>> rejected = post("/api/v1/auth/register/merchant", Map.of(
                "mobileNumber", mobile, "otp", code, "password", PASSWORD, "firstName", "Owner", "business", business));
        business.put("categoryCode", "spa");
        ResponseEntity<Map<String, Object>> accepted = post("/api/v1/auth/register/merchant", Map.of(
                "mobileNumber", mobile, "otp", code, "password", PASSWORD, "firstName", "Owner", "business", business));

        assertThat(rejected.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(rejected)).isEqualTo("Unknown or inactive merchant category");
        assertThat(accepted.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void customerMobileCannotRegisterAsANewMerchantOwner() {
        String mobile = randomMobile();
        signUpCustomer(mobile, "Rahul");

        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/otp/request",
                Map.of("mobileNumber", mobile, "purpose", "REGISTER"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @SuppressWarnings("unchecked")
    void existingCustomerCanRegisterABusinessAndKeepsTheCustomerRole() throws SQLException {
        String mobile = randomMobile();
        String token = signUpCustomer(mobile, "Anita");

        ResponseEntity<Map<String, Object>> created = send("POST", "/api/v1/me/merchants",
                Map.of("businessName", "Anita Laundry", "categoryCode", "LAUNDRY"), token);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(created).get("status")).isEqualTo("PENDING");
        assertThat(data(created).get("mobileNumber")).isEqualTo("+91" + mobile);
        long merchantId = ((Number) data(created).get("id")).longValue();
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallets WHERE merchant_id = ?", merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.qr_merchant_qr_codes WHERE merchant_id = ?", merchantId)).isEqualTo(1);
        Map<String, Object> me = data(get("/api/v1/me", token));
        assertThat((List<Object>) me.get("roles")).containsExactlyInAnyOrder("CUSTOMER", "MERCHANT_USER");
        assertThat((List<Object>) me.get("merchantMemberships")).hasSize(1);
        assertThat(signIn("/api/v1/auth/login/merchant", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(signIn("/api/v1/auth/login/customer", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void merchantDetailsAreVisibleOnlyToMembers() {
        Map<String, Object> registration = signUpMerchant(randomMobile(), "Zen Spa");
        long merchantId = merchantIdOf(registration);
        String outsider = signUpCustomer(randomMobile(), "Vikram");

        assertThat(get("/api/v1/merchants/" + merchantId, tokenOf(registration)).getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<Map<String, Object>> hidden = get("/api/v1/merchants/" + merchantId, outsider);
        assertThat(hidden.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(message(hidden)).isEqualTo("Merchant not found");
    }

    @Test
    void adminApprovalOpensTheLedgerExactlyOnceAndFollowsTheLifecycle() throws SQLException {
        long merchantId = merchantIdOf(signUpMerchant(randomMobile(), "Fresh Mart"));
        String admin = adminToken();

        ResponseEntity<Map<String, Object>> approved = setMerchantStatus(merchantId, "ACTIVE", admin);
        ResponseEntity<Map<String, Object>> approvedAgain = setMerchantStatus(merchantId, "ACTIVE", admin);
        ResponseEntity<Map<String, Object>> suspended = setMerchantStatus(merchantId, "SUSPENDED", admin);
        ResponseEntity<Map<String, Object>> reactivated = setMerchantStatus(merchantId, "ACTIVE", admin);

        assertThat(approved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(approved).get("status")).isEqualTo("ACTIVE");
        assertThat(approvedAgain.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(data(suspended).get("status")).isEqualTo("SUSPENDED");
        assertThat(data(reactivated).get("status")).isEqualTo("ACTIVE");
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallets WHERE merchant_id = ? AND currency = 'INR' "
                + "AND total_sales = 0 AND wallet_balance = 0 AND status = 'ACTIVE'", merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.audit_logs WHERE merchant_id = ? AND action = 'MERCHANT_STATUS_CHANGED'",
                merchantId)).isEqualTo(3);
    }

    @Test
    void rejectedMerchantCannotBeApprovedLater() {
        long merchantId = merchantIdOf(signUpMerchant(randomMobile(), "Bad Actor"));
        String admin = adminToken();

        assertThat(setMerchantStatus(merchantId, "REJECTED", admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(setMerchantStatus(merchantId, "ACTIVE", admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void onlyPlatformAdminsCanReviewMerchants() {
        Map<String, Object> registration = signUpMerchant(randomMobile(), "Self Approver");

        ResponseEntity<Map<String, Object>> selfApprove = setMerchantStatus(merchantIdOf(registration), "ACTIVE",
                tokenOf(registration));
        ResponseEntity<Map<String, Object>> list = get("/api/v1/admin/merchants", tokenOf(registration));

        assertThat(selfApprove.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @SuppressWarnings("unchecked")
    void adminSeesPendingMerchants() {
        long merchantId = merchantIdOf(signUpMerchant(randomMobile(), "Queue Check"));

        ResponseEntity<Map<String, Object>> page = get("/api/v1/admin/merchants?status=PENDING&size=100", adminToken());

        assertThat(page.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> body = data(page);
        assertThat(((Number) body.get("totalElements")).longValue()).isPositive();
        long total = ((Number) body.get("totalElements")).longValue();
        if (total <= 100) {
            assertThat((List<Map<String, Object>>) body.get("content"))
                    .anySatisfy(m -> assertThat(((Number) m.get("id")).longValue()).isEqualTo(merchantId));
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void categoriesArePublic() {
        ResponseEntity<Map<String, Object>> response = client().get().uri("/api/v1/merchant-categories")
                .retrieve().onStatus(status -> true, (request, resp) -> { }).toEntity(JSON_MAP);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List<Map<String, Object>>) response.getBody().get("data"))
                .anySatisfy(category -> assertThat(category.get("code")).isEqualTo("SALON"));
    }
}
