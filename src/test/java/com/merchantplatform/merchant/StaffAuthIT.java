package com.merchantplatform.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;
import com.merchantplatform.support.SchemaFingerprint;

/**
 * Authentication Part 3: owner creates staff accounts with PINs or invites existing users,
 * staff portal login, role checks and immediate loss of access when removed.
 */
class StaffAuthIT extends AbstractPostgresIT {

    private static final String STAFF_PIN = "1234";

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
                Map.of("mobileNumber", mobile, "firstName", "Sam", "pin", STAFF_PIN, "role", role),
                merchant.ownerToken());
    }

    /** Creates a brand-new staff login and signs in with its PIN. */
    private String registeredStaff(ApprovedMerchant merchant, String mobile, String role) {
        assertThat(addStaff(merchant, mobile, role).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ResponseEntity<Map<String, Object>> login = post("/api/v1/auth/login/staff",
                Map.of("mobileNumber", mobile, "pin", STAFF_PIN));
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) data(login).get("accessToken");
    }

    @Test
    @SuppressWarnings("unchecked")
    void ownerCreatesActiveStaffAccountAndStaffSignsInWithPin() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Royal Salon");
        String mobile = randomMobile();

        ResponseEntity<Map<String, Object>> added = addStaff(merchant, mobile, "MERCHANT_CASHIER");
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> staff = data(added);
        assertThat(staff).containsEntry("status", "ACTIVE").containsEntry("accountStatus", "ACTIVE")
                .containsEntry("role", "MERCHANT_CASHIER");
        assertThat(staff).doesNotContainKey("pin").doesNotContainKey("password");
        long userId = ((Number) staff.get("userId")).longValue();
        long staffId = ((Number) staff.get("staffId")).longValue();
        assertThat(queryLong("SELECT count(*) FROM app.identity_users WHERE id = ? AND status = 'ACTIVE' "
                + "AND type = 'STAFF' AND password_hash IS NOT NULL", userId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_staff WHERE id = ? AND user_id = ? "
                + "AND merchant_id = ? AND status = 'ACTIVE'", staffId, userId, merchant.merchantId())).isEqualTo(1);

        ResponseEntity<Map<String, Object>> loggedIn = post("/api/v1/auth/login/staff",
                Map.of("mobileNumber", mobile, "pin", STAFF_PIN));
        assertThat(loggedIn.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> user = (Map<String, Object>) data(loggedIn).get("user");
        assertThat(user.get("type")).isEqualTo("STAFF");
        List<Map<String, Object>> memberships = (List<Map<String, Object>>) user.get("merchantMemberships");
        assertThat(memberships).singleElement().satisfies(m -> {
            assertThat(m).containsEntry("role", "MERCHANT_CASHIER").containsEntry("status", "ACTIVE");
            assertThat(((Number) m.get("merchantId")).longValue()).isEqualTo(merchant.merchantId());
        });

        assertThat(post("/api/v1/auth/login/staff", Map.of("mobileNumber", mobile, "pin", "9999"))
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(signIn("/api/v1/auth/login/merchant", mobile, STAFF_PIN).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(signIn("/api/v1/auth/login/customer", mobile, STAFF_PIN).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        String staffToken = (String) data(loggedIn).get("accessToken");
        assertThat(get("/api/v1/merchants/" + merchant.merchantId(), staffToken).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void staffDetailsReturnPhotoUrlPresenceAndNoMerchantFields() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Staff Details");
        ResponseEntity<Map<String, Object>> added = addStaff(merchant, randomMobile(), "MERCHANT_CASHIER");
        long staffId = ((Number) data(added).get("staffId")).longValue();
        long userId = ((Number) data(added).get("userId")).longValue();
        update("UPDATE app.identity_users SET profile_image_url = ? WHERE id = ?", "staff/avatar.png", userId);

        Map<String, Object> details = data(get(
                "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + staffId, merchant.ownerToken()));
        Map<String, Object> missing = data(get(
                "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + Long.MAX_VALUE, merchant.ownerToken()));

        assertThat(details).containsEntry("present", true)
                .containsEntry("profileImageUrl", "http://localhost:" + port
                        + "/api/v1/profile-photos/STAFF/" + userId)
                .doesNotContainKeys("merchantId", "merchantName", "businessName");
        assertThat(missing).containsEntry("present", false)
                .doesNotContainKeys("merchantId", "merchantName", "businessName");
    }

    @Test
    @SuppressWarnings("unchecked")
    void ownerCanFetchOnlyTransactionsAttributedToTheRequestedStaffMember() {
        ApprovedMerchant merchant = approvedMerchant("Staff Transaction History");
        String firstStaffMobile = randomMobile();
        String secondStaffMobile = randomMobile();
        ResponseEntity<Map<String, Object>> firstStaff = addStaff(merchant, firstStaffMobile, "MERCHANT_CASHIER");
        ResponseEntity<Map<String, Object>> secondStaff = addStaff(merchant, secondStaffMobile, "MERCHANT_CASHIER");
        long firstStaffId = ((Number) data(firstStaff).get("staffId")).longValue();
        long secondStaffId = ((Number) data(secondStaff).get("staffId")).longValue();
        String firstStaffToken = staffToken(firstStaffMobile);
        String secondStaffToken = staffToken(secondStaffMobile);

        recordGuestCheckout(merchant, firstStaffToken);
        recordGuestCheckout(merchant, secondStaffToken);

        Map<String, Object> response = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff/"
                + firstStaffId + "/transactions", merchant.ownerToken()));
        Map<String, Object> page = (Map<String, Object>) response;
        List<Map<String, Object>> transactions = (List<Map<String, Object>>) page.get("content");

        assertThat(transactions).hasSize(1);
        assertThat(((Number) transactions.get(0).get("staffId")).longValue()).isEqualTo(firstStaffId);
        assertThat(((Number) transactions.get(0).get("staffId")).longValue()).isNotEqualTo(secondStaffId);
        assertThat(transactions.get(0)).containsEntry("referenceType", "GUEST_CHECKOUT");
    }

    private String staffToken(String mobile) {
        ResponseEntity<Map<String, Object>> login = post("/api/v1/auth/login/staff",
                Map.of("mobileNumber", mobile, "pin", STAFF_PIN));
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) data(login).get("accessToken");
    }

    private void recordGuestCheckout(ApprovedMerchant merchant, String staffToken) {
        ResponseEntity<Map<String, Object>> response = client().post()
                .uri("/api/v1/merchants/" + merchant.merchantId() + "/wallet/guest-checkouts")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(Map.of("amount", 12.50, "paymentMethod", "CASH", "description", "Staff history test"))
                .retrieve()
                .onStatus(status -> true, (request, errorResponse) -> { })
                .toEntity(JSON_MAP);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void staffCannotBeAddedBeforeTheMerchantIsApproved() {
        Map<String, Object> pending = signUpMerchant(randomMobile(), "Not Yet Approved");

        ResponseEntity<Map<String, Object>> response = send("POST", "/api/v1/merchants/" + merchantIdOf(pending) + "/staff",
                Map.of("mobileNumber", randomMobile(), "firstName", "Early", "pin", STAFF_PIN,
                        "role", "MERCHANT_CASHIER"), tokenOf(pending));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(message(response)).isEqualTo("This action is available after the merchant is approved");
    }

    @Test
    void cashierAndManagerCannotManageStaff() {
        ApprovedMerchant merchant = approvedMerchant("Speedy Wash");
        String cashier = registeredStaff(merchant, randomMobile(), "MERCHANT_CASHIER");
        String manager = registeredStaff(merchant, randomMobile(), "MERCHANT_MANAGER");
        String staffPath = "/api/v1/merchants/" + merchant.merchantId() + "/staff";

        for (String token : List.of(cashier, manager)) {
            ResponseEntity<Map<String, Object>> add = send("POST", staffPath,
                    Map.of("mobileNumber", randomMobile(), "firstName", "X", "pin", STAFF_PIN,
                            "role", "MERCHANT_CASHIER"), token);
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
                Map.of("mobileNumber", randomMobile(), "firstName", "X", "pin", STAFF_PIN,
                        "role", "MERCHANT_CASHIER"), merchantB.ownerToken());

        assertThat(list.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(add.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @SuppressWarnings("unchecked")
    void removedStaffLoseAccessImmediatelyEvenWithAValidToken() {
        ApprovedMerchant merchant = approvedMerchant("Clean Clothes");
        String mobile = randomMobile();
        String staffToken = registeredStaff(merchant, mobile, "MERCHANT_CASHIER");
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
        assertThat(post("/api/v1/auth/login/staff", Map.of("mobileNumber", mobile, "pin", STAFF_PIN))
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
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
    void ownerMembershipCannotBeChanged() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Owner Guard");
        long ownerStaffId = queryLong("SELECT id FROM app.merchant_staff WHERE merchant_id = ? AND role = 'MERCHANT_OWNER'",
                merchant.merchantId());

        ResponseEntity<Map<String, Object>> response = send("PATCH",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + ownerStaffId, Map.of("status", "INACTIVE"),
                merchant.ownerToken());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @SuppressWarnings("unchecked")
    void staffListExcludesMerchantOwnerMembership() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Staff List");
        ResponseEntity<Map<String, Object>> added = addStaff(merchant, randomMobile(), "MERCHANT_CASHIER");
        long userId = ((Number) data(added).get("userId")).longValue();
        update("UPDATE app.identity_users SET profile_image_url = ? WHERE id = ?", "staff/avatar.png", userId);

        Map<String, Object> page = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff",
                merchant.ownerToken()));
        List<Map<String, Object>> staff = (List<Map<String, Object>>) page.get("content");

        assertThat(page).containsEntry("present", true);
        assertThat(staff).hasSize(1);
        assertThat(staff.get(0)).containsEntry("role", "MERCHANT_CASHIER")
                .containsEntry("profileImageUrl", "http://localhost:" + port
                        + "/api/v1/profile-photos/STAFF/" + userId);
        assertThat(page.get("totalElements")).isEqualTo(1);
    }

    @Test
    void staffListReportsAbsentWhenMerchantHasNoStaff() {
        ApprovedMerchant merchant = approvedMerchant("No Staff Yet");

        Map<String, Object> page = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff",
                merchant.ownerToken()));

        assertThat(page).containsEntry("present", false);
        assertThat((List<?>) page.get("content")).isEmpty();
        assertThat(page.get("totalElements")).isEqualTo(0);
    }

    @Test
    void removedStaffCanBeReinvitedAndMustActivateAgain() {
        ApprovedMerchant merchant = approvedMerchant("Second Chance");
        String mobile = randomMobile();
        ResponseEntity<Map<String, Object>> added = addStaff(merchant, mobile, "MERCHANT_CASHIER");
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long staffId = ((Number) data(added).get("staffId")).longValue();
        send("PATCH", "/api/v1/merchants/" + merchant.merchantId() + "/staff/" + staffId, Map.of("status", "INACTIVE"),
                merchant.ownerToken());

        ResponseEntity<Map<String, Object>> reinvited = addStaff(merchant, mobile, "MERCHANT_MANAGER");

        assertThat(reinvited.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(reinvited)).containsEntry("status", "PENDING").containsEntry("role", "MERCHANT_MANAGER");
    }

    @Test
    void pinIsRequiredAndRoleDefaultsToCashier() {
        ApprovedMerchant merchant = approvedMerchant("PIN Validation");
        String mobile = randomMobile();

        ResponseEntity<Map<String, Object>> missingPin = send("POST",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff",
                Map.of("mobileNumber", randomMobile(), "firstName", "No Pin"), merchant.ownerToken());
        ResponseEntity<Map<String, Object>> registered = send("POST",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff",
                Map.of("mobileNumber", mobile, "firstName", "Rahul", "lastName", "Patil",
                        "email", "rahul@example.com", "pin", STAFF_PIN), merchant.ownerToken());
        ResponseEntity<Map<String, Object>> invalidPin = send("POST",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff",
                Map.of("mobileNumber", randomMobile(), "firstName", "Invalid", "pin", "123"), merchant.ownerToken());

        assertThat(missingPin.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(registered.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(data(registered)).containsEntry("role", "MERCHANT_CASHIER")
                .containsEntry("status", "ACTIVE").containsEntry("accountStatus", "ACTIVE");
        assertThat(invalidPin.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(post("/api/v1/auth/login/staff", Map.of("mobileNumber", mobile, "pin", STAFF_PIN))
                .getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void schemaIsStillUnchangedAfterMerchantAndStaffTraffic() {
        ApprovedMerchant merchant = approvedMerchant("Fingerprint Check");
        registeredStaff(merchant, randomMobile(), "MERCHANT_CASHIER");

        assertThat(SchemaFingerprint.of(DB_URL, DB_USER, DB_PASSWORD)).isEqualTo(BASELINE_FINGERPRINT);
    }

    @SuppressWarnings("unchecked")
    private long firstStaffId(ApprovedMerchant merchant, String status) {
        Map<String, Object> page = data(get("/api/v1/merchants/" + merchant.merchantId() + "/staff?status=" + status,
                merchant.ownerToken()));
        return ((Number) ((List<Map<String, Object>>) page.get("content")).get(0).get("staffId")).longValue();
    }
}
