package com.merchantplatform.customer;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;

class CustomerFamilyIT extends AbstractPostgresIT {

    @Test
    void familiesRemainIndependentAndShowOwnersLiveMerchantWalletBalances() throws SQLException {
        String ownerAMobile = randomMobile();
        String ownerBMobile = randomMobile();
        String ownerAToken = signUpCustomer(ownerAMobile, "Family Owner A");
        String ownerBToken = signUpCustomer(ownerBMobile, "Family Owner B");
        long ownerAUserId = customerUserId(ownerAMobile);
        long ownerBUserId = customerUserId(ownerBMobile);
        ApprovedMerchant merchant = approvedMerchant("Family Wallet Merchant");

        assertThat(queryLong("SELECT count(*) FROM app.customer_families WHERE owner_user_id = ?",
                ownerAUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_families WHERE owner_user_id = ?",
                ownerBUserId)).isEqualTo(1);
        assertThat(topUp(merchant, ownerAUserId, "100.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(merchant, ownerBUserId, "50.0000").getStatusCode()).isEqualTo(HttpStatus.OK);

        assertThat(addMember(ownerAToken, ownerBMobile, "Family Owner B").getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        List<Map<String, Object>> ownerBViews = walletViews(ownerBToken);
        assertBalance(ownerBViews, "INDIVIDUAL", ownerBUserId, "50.0000");
        assertBalance(ownerBViews, "MEMBER_FAMILY", ownerAUserId, "100.0000");

        assertThat(topUp(merchant, ownerAUserId, "25.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertBalance(walletViews(ownerBToken), "MEMBER_FAMILY", ownerAUserId, "125.0000");

        assertThat(addMember(ownerBToken, ownerAMobile, "Family Owner A").getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
        List<Map<String, Object>> ownerAViews = walletViews(ownerAToken);
        assertBalance(ownerAViews, "INDIVIDUAL", ownerAUserId, "125.0000");
        assertBalance(ownerAViews, "OWN_FAMILY", ownerAUserId, "125.0000");
        assertBalance(ownerAViews, "MEMBER_FAMILY", ownerBUserId, "50.0000");
        assertBalance(walletViews(ownerBToken), "OWN_FAMILY", ownerBUserId, "50.0000");

        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members member "
                + "JOIN app.customer_families family ON family.id = member.customer_family_id "
                + "WHERE member.user_id = ? AND family.owner_user_id = ? "
                + "AND member.status = 'ACTIVE'", ownerBUserId, ownerAUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members member "
                + "JOIN app.customer_families family ON family.id = member.customer_family_id "
                + "WHERE member.user_id = ? AND family.owner_user_id = ? "
                + "AND member.status = 'ACTIVE'", ownerAUserId, ownerBUserId)).isEqualTo(1);
        assertThat(balance(ownerAUserId, merchant.merchantId())).isEqualByComparingTo("125.0000");
        assertThat(balance(ownerBUserId, merchant.merchantId())).isEqualByComparingTo("50.0000");
    }

    @Test
    void removingAndReaddingMembershipDoesNotDeleteTheFamilyOrCustomerWallet() throws SQLException {
        String ownerMobile = randomMobile();
        String memberMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Membership Owner");
        String memberToken = signUpCustomer(memberMobile, "Membership Member");
        long ownerUserId = customerUserId(ownerMobile);
        long memberUserId = customerUserId(memberMobile);

        ResponseEntity<Map<String, Object>> added = addMember(ownerToken, memberMobile, "Membership Member");
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> members = (List<Map<String, Object>>) data(added);
        long membershipId = ((Number) members.get(0).get("familyMemberId")).longValue();
        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);

        assertThat(send("DELETE", "/api/v1/customers/families/me/members/" + membershipId,
                null, ownerToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE id = ? AND status = 'INACTIVE'", membershipId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_families "
                + "WHERE id = ? AND owner_user_id = ?", familyId, ownerUserId)).isEqualTo(1);

        ResponseEntity<Map<String, Object>> readded = addMember(ownerToken, memberMobile, "Membership Member");
        assertThat(readded.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> reactivatedMembers = (List<Map<String, Object>>) data(readded);
        assertThat(reactivatedMembers.get(0).get("familyMemberId")).isEqualTo(membershipId);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ? AND status = 'ACTIVE'",
                familyId, memberUserId)).isEqualTo(1);
        assertThat(get("/api/v1/customers/families/me", ownerToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/api/v1/customers/families/me", memberToken).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private ResponseEntity<Map<String, Object>> addMember(String ownerToken, String memberMobile, String name) {
        return send("POST", "/api/v1/customers/families/me/members",
                Map.of("members", List.of(Map.of(
                        "name", name,
                        "mobNo", memberMobile,
                        "relation", "family"))), ownerToken);
    }

    private List<Map<String, Object>> walletViews(String token) {
        ResponseEntity<Map<String, Object>> response = get("/api/v1/customers/wallet-visibility", token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> views = (List<Map<String, Object>>) data(response);
        return views;
    }

    private static void assertBalance(
            List<Map<String, Object>> views, String walletView, long walletOwnerUserId, String expectedBalance) {
        assertThat(views)
                .anySatisfy(view -> {
                    assertThat(view.get("walletView")).isEqualTo(walletView);
                    assertThat(((Number) view.get("walletOwnerUserId")).longValue()).isEqualTo(walletOwnerUserId);
                    assertThat(new BigDecimal(view.get("balance").toString()))
                            .isEqualByComparingTo(expectedBalance);
                });
    }

    private ApprovedMerchant approvedMerchant(String businessName) {
        Map<String, Object> registration = signUpMerchant(randomMobile(), businessName);
        long merchantId = merchantIdOf(registration);
        assertThat(setMerchantStatus(merchantId, "ACTIVE", adminToken()).getStatusCode()).isEqualTo(HttpStatus.OK);
        return new ApprovedMerchant(merchantId, tokenOf(registration));
    }

    private ResponseEntity<Map<String, Object>> topUp(ApprovedMerchant merchant, long customerUserId, String amount) {
        return client().post()
                .uri("/api/v1/merchants/" + merchant.merchantId() + "/customers/" + customerUserId
                        + "/wallet/top-ups")
                .header("Authorization", "Bearer " + merchant.ownerToken())
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(Map.of("amount", new BigDecimal(amount), "paymentMethod", "CASH"))
                .retrieve()
                .onStatus(status -> true, (request, response) -> { })
                .toEntity(JSON_MAP);
    }

    private static long customerUserId(String mobile) throws SQLException {
        return queryLong("SELECT id FROM app.identity_users WHERE mobile_number = ?", "+91" + mobile);
    }

    private static BigDecimal balance(long customerUserId, long merchantId) throws SQLException {
        try (var connection = jdbc();
             var statement = connection.prepareStatement(
                     "SELECT balance FROM app.customer_wallet_accounts WHERE customer_id = ? AND merchant_id = ?")) {
            statement.setLong(1, customerUserId);
            statement.setLong(2, merchantId);
            try (var result = statement.executeQuery()) {
                assertThat(result.next()).isTrue();
                return result.getBigDecimal(1);
            }
        }
    }

    private record ApprovedMerchant(long merchantId, String ownerToken) {}
}
