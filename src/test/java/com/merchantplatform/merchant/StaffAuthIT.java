package com.merchantplatform.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;
import com.merchantplatform.support.SchemaFingerprint;

/**
 * Authentication Part 3: owner adds staff, staff activate their login with an OTP or accept an invitation,
 * staff portal login, role checks and immediate loss of access when removed.
 */
class StaffAuthIT extends AbstractPostgresIT {

    private static final String STAFF_PASSWORD = "Staff1234";

    private record ApprovedMerchant(long merchantId, String ownerToken) {
    }

    private ApprovedMerchant approvedMerchant(String name) {
        Map<String, Object> registration = signUpMerchant(randomMobile(), name);
        long merchantId = merchantIdOf(registration);
        assertThat(setMerchantStatus(merchantId, "ACTIVE", adminToken()).getStatusCode()).isEqualTo(HttpStatus.OK);
        return new ApprovedMerchant(merchantId, tokenOf(registration));
    }

    private ResponseEntity<Map<String, Object>> addStaff(ApprovedMerchant merchant, String mobile, String role) {
        return send("POST", "/api/v1/merchants/" + merchant.merchantId() + "/staff",
                Map.of("mobileNumber", mobile, "firstName", "Sam", "role", role), merchant.ownerToken());
    }

    /** Adds a brand-new number as staff, activates it and returns the staff token. */
    private String activatedStaff(ApprovedMerchant merchant, String mobile, String role) {
        assertThat(addStaff(merchant, mobile, role).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ResponseEntity<Map<String, Object>> activated = post("/api/v1/auth/staff/activate", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "STAFF_ACTIVATION"), "password", STAFF_PASSWORD));
        assertThat(activated.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) data(activated).get("accessToken");
    }

    @Test
    @SuppressWarnings("unchecked")
    void newStaffActivatesWithOtpAndSignsInToTheStaffPortalOnly() {
        ApprovedMerchant merchant = approvedMerchant("Royal Salon");
        String mobile = randomMobile();

        ResponseEntity<Map<String, Object>> added = addStaff(merchant, mobile, "MERCHANT_CASHIER");
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(added)).containsEntry("status", "PENDING").containsEntry("accountStatus", "PENDING")
                .containsEntry("nextStep", "ACTIVATE_ACCOUNT_WITH_OTP").containsEntry("role", "MERCHANT_CASHIER");

        // No password yet: cannot sign in before activation.
        assertThat(signIn("/api/v1/auth/login/staff", mobile, STAFF_PASSWORD).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        ResponseEntity<Map<String, Object>> activated = post("/api/v1/auth/staff/activate", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "STAFF_ACTIVATION"), "password", STAFF_PASSWORD));
        assertThat(activated.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> user = (Map<String, Object>) data(activated).get("user");
        assertThat(user.get("type")).isEqualTo("STAFF");
        List<Map<String, Object>> memberships = (List<Map<String, Object>>) user.get("merchantMemberships");
        assertThat(memberships).singleElement().satisfies(m -> {
            assertThat(m).containsEntry("role", "MERCHANT_CASHIER").containsEntry("status", "ACTIVE");
            assertThat(((Number) m.get("merchantId")).longValue()).isEqualTo(merchant.merchantId());
        });

        assertThat(signIn("/api/v1/auth/login/staff", mobile, STAFF_PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(signIn("/api/v1/auth/login/merchant", mobile, STAFF_PASSWORD).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(signIn("/api/v1/auth/login/customer", mobile, STAFF_PASSWORD).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        String staffToken = (String) data(activated).get("accessToken");
        assertThat(get("/api/v1/merchants/" + merchant.merchantId(), staffToken).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void staffCannotBeAddedBeforeTheMerchantIsApproved() {
        Map<String, Object> pending = signUpMerchant(randomMobile(), "Not Yet Approved");

        ResponseEntity<Map<String, Object>> response = send("POST", "/api/v1/merchants/" + merchantIdOf(pending) + "/staff",
                Map.of("mobileNumber", randomMobile(), "firstName", "Early", "role", "MERCHANT_CASHIER"), tokenOf(pending));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("This action is available after the merchant is approved");
    }

    @Test
    void cashierAndManagerCannotManageStaff() {
        ApprovedMerchant merchant = approvedMerchant("Speedy Wash");
        String cashier = activatedStaff(merchant, randomMobile(), "MERCHANT_CASHIER");
        String manager = activatedStaff(merchant, randomMobile(), "MERCHANT_MANAGER");
        String staffPath = "/api/v1/merchants/" + merchant.merchantId() + "/staff";

        for (String token : List.of(cashier, manager)) {
            ResponseEntity<Map<String, Object>> add = send("POST", staffPath,
                    Map.of("mobileNumber", randomMobile(), "firstName", "X", "role", "MERCHANT_CASHIER"), token);
            assertThat(add.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
            assertThat(get(staffPath, token).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
    }

    @Test
    void anotherMerchantCannotSeeOrChangeStaff() {
        ApprovedMerchant merchantA = approvedMerchant("Merchant A");
        ApprovedMerchant merchantB = approvedMerchant("Merchant B");

        ResponseEntity<Map<String, Object>> list = get("/api/v1/merchants/" + merchantA.merchantId() + "/staff",
                merchantB.ownerToken());
        ResponseEntity<Map<String, Object>> add = send("POST", "/api/v1/merchants/" + merchantA.merchantId() + "/staff",
                Map.of("mobileNumber", randomMobile(), "firstName", "X", "role", "MERCHANT_CASHIER"), merchantB.ownerToken());

        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @SuppressWarnings("unchecked")
    void removedStaffLoseAccessImmediatelyEvenWithAValidToken() {
        ApprovedMerchant merchant = approvedMerchant("Clean Clothes");
        String mobile = randomMobile();
        String staffToken = activatedStaff(merchant, mobile, "MERCHANT_CASHIER");
        Map<String, Object> page = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff?status=ACTIVE",
                merchant.ownerToken()));
        long staffId = ((List<Map<String, Object>>) page.get("content")).stream()
                .filter(s -> "MERCHANT_CASHIER".equals(s.get("role")))
                .map(s -> ((Number) s.get("staffId")).longValue())
                .findFirst().orElseThrow();

        ResponseEntity<Map<String, Object>> removed = send("PATCH",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + staffId, Map.of("status", "INACTIVE"),
                merchant.ownerToken());

        assertThat(removed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(removed).get("status")).isEqualTo("INACTIVE");
        assertThat(get("/api/v1/merchants/" + merchant.merchantId(), staffToken).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(signIn("/api/v1/auth/login/staff", mobile, STAFF_PASSWORD).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @SuppressWarnings("unchecked")
    void existingCustomerMustAcceptBeforeGettingAccess() {
        ApprovedMerchant merchant = approvedMerchant("Fit Club");
        String mobile = randomMobile();
        String customerToken = signUpCustomer(mobile, "Kavya");

        ResponseEntity<Map<String, Object>> added = addStaff(merchant, mobile, "MERCHANT_MANAGER");
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(added)).containsEntry("nextStep", "ACCEPT_INVITATION").containsEntry("accountStatus", "ACTIVE");
        assertThat(get("/api/v1/merchants/" + merchant.merchantId(), customerToken).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(signIn("/api/v1/auth/login/staff", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        List<Map<String, Object>> invitations = (List<Map<String, Object>>) get("/api/v1/me/staff-memberships", customerToken)
                .getBody().get("data");
        long membershipId = ((Number) invitations.get(0).get("membershipId")).longValue();
        assertThat(invitations.get(0)).containsEntry("status", "PENDING");

        ResponseEntity<Map<String, Object>> accepted = send("POST",
                "/api/v1/me/staff-memberships/" + membershipId + "/accept", null, customerToken);

        assertThat(accepted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(accepted).get("status")).isEqualTo("ACTIVE");
        assertThat(get("/api/v1/merchants/" + merchant.merchantId(), customerToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(signIn("/api/v1/auth/login/staff", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(signIn("/api/v1/auth/login/customer", mobile, PASSWORD).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @SuppressWarnings("unchecked")
    void declinedInvitationGivesNoAccessAndCannotBeAcceptedLater() {
        ApprovedMerchant merchant = approvedMerchant("Tasty Cafe");
        String mobile = randomMobile();
        String customerToken = signUpCustomer(mobile, "Imran");
        addStaff(merchant, mobile, "MERCHANT_CASHIER");
        long membershipId = ((Number) ((List<Map<String, Object>>) get("/api/v1/me/staff-memberships", customerToken)
                .getBody().get("data")).get(0).get("membershipId")).longValue();

        ResponseEntity<Map<String, Object>> declined = send("POST",
                "/api/v1/me/staff-memberships/" + membershipId + "/decline", null, customerToken);
        ResponseEntity<Map<String, Object>> acceptLater = send("POST",
                "/api/v1/me/staff-memberships/" + membershipId + "/accept", null, customerToken);

        assertThat(declined.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(declined).get("status")).isEqualTo("DECLINED");
        assertThat(acceptLater.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(get("/api/v1/merchants/" + merchant.merchantId(), customerToken).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void someoneElsesInvitationCannotBeAccepted() {
        ApprovedMerchant merchant = approvedMerchant("Private Invite");
        String invitee = randomMobile();
        assertThat(addStaff(merchant, invitee, "MERCHANT_CASHIER").getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String intruder = signUpCustomer(randomMobile(), "Intruder");

        // Membership ids are sequential; try a range around the invitation without knowing it.
        for (long id = 1; id <= 200; id++) {
            ResponseEntity<Map<String, Object>> attempt = send("POST", "/api/v1/me/staff-memberships/" + id + "/accept",
                    null, intruder);
            assertThat(attempt.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }
    }

    @Test
    void duplicateStaffIsRejected() {
        ApprovedMerchant merchant = approvedMerchant("No Duplicates");
        String mobile = randomMobile();
        assertThat(addStaff(merchant, mobile, "MERCHANT_CASHIER").getStatusCode()).isEqualTo(HttpStatus.CREATED);

        assertThat(addStaff(merchant, mobile, "MERCHANT_MANAGER").getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    @SuppressWarnings("unchecked")
    void ownerMembershipCannotBeChanged() {
        ApprovedMerchant merchant = approvedMerchant("Owner Guard");
        Map<String, Object> page = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff", merchant.ownerToken()));
        long ownerStaffId = ((List<Map<String, Object>>) page.get("content")).stream()
                .filter(s -> "MERCHANT_OWNER".equals(s.get("role")))
                .map(s -> ((Number) s.get("staffId")).longValue())
                .findFirst().orElseThrow();

        ResponseEntity<Map<String, Object>> response = send("PATCH",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + ownerStaffId, Map.of("status", "INACTIVE"),
                merchant.ownerToken());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void removedStaffCanBeReinvitedAndMustActivateAgain() {
        ApprovedMerchant merchant = approvedMerchant("Second Chance");
        String mobile = randomMobile();
        assertThat(addStaff(merchant, mobile, "MERCHANT_CASHIER").getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long staffId = firstStaffId(merchant, "PENDING");
        send("PATCH", "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + staffId, Map.of("status", "INACTIVE"),
                merchant.ownerToken());

        ResponseEntity<Map<String, Object>> reinvited = addStaff(merchant, mobile, "MERCHANT_MANAGER");

        assertThat(reinvited.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(reinvited)).containsEntry("status", "PENDING").containsEntry("role", "MERCHANT_MANAGER");
    }

    @Test
    void staffActivationOtpIsOnlyIssuedToPendingStaffAccounts() {
        String unknown = randomMobile();
        String customer = randomMobile();
        signUpCustomer(customer, "Already Active");

        assertThat(otp(unknown, "STAFF_ACTIVATION")).isNull();
        assertThat(otp(customer, "STAFF_ACTIVATION")).isNull();
    }

    @Test
    void schemaIsStillUnchangedAfterMerchantAndStaffTraffic() {
        ApprovedMerchant merchant = approvedMerchant("Fingerprint Check");
        activatedStaff(merchant, randomMobile(), "MERCHANT_CASHIER");

        assertThat(SchemaFingerprint.of(DB_URL, DB_USER, DB_PASSWORD)).isEqualTo(BASELINE_FINGERPRINT);
    }

    @SuppressWarnings("unchecked")
    private long firstStaffId(ApprovedMerchant merchant, String status) {
        Map<String, Object> page = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff?status=" + status,
                merchant.ownerToken()));
        return ((Number) ((List<Map<String, Object>>) page.get("content")).get(0).get("staffId")).longValue();
    }
}
