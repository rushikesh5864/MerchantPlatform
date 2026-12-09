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

class CustomerFamilyWalletPermissionIT extends AbstractPostgresIT {

    @Test
    void ownerCanGrantReplaceAndRevokePerMemberWalletVisibility() throws SQLException {
        String ownerMobile = randomMobile();
        String memberMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Wallet Owner");
        String memberToken = signUpCustomer(memberMobile, "Wallet Member");
        long ownerUserId = customerUserId(ownerMobile);
        long memberUserId = customerUserId(memberMobile);
        long familyId = createFamily(ownerUserId);

        ApprovedMerchant habib = approvedMerchant("Habib Salon");
        ApprovedMerchant carWash = approvedMerchant("Car Wash");
        assertThat(topUp(habib, ownerUserId, "100.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(carWash, ownerUserId, "200.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        long habibWalletId = walletId(ownerUserId, habib.merchantId());
        long carWashWalletId = walletId(ownerUserId, carWash.merchantId());

        ResponseEntity<Map<String, Object>> addMember = send(
                "POST",
                "/api/v1/customers/families/" + familyId + "/members",
                Map.of("members", List.of(Map.of(
                        "name", "Wallet Member",
                        "mobNo", memberMobile,
                        "relation", "family",
                        "merchantCode", "FAMILY"))),
                ownerToken);
        assertThat(addMember.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> addedMembers = (List<Map<String, Object>>) data(addMember);
        long familyMemberId = ((Number) addedMembers.get(0).get("familyMemberId")).longValue();

        ResponseEntity<Map<String, Object>> options = get(
                "/api/v1/customers/families/" + familyId + "/wallet-options", ownerToken);
        assertThat(options.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> walletOptions = (List<Map<String, Object>>) data(options);
        assertThat(walletOptions).extracting(option -> option.get("walletAccountId"))
                .containsExactlyInAnyOrder(habibWalletId, carWashWalletId);

        assertThat(familyWallets(familyId, memberToken)).isEmpty();
        assertThat(replacePermissions(familyId, familyMemberId, List.of(habibWalletId), ownerToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Map<String, Object>> sharedWallets = familyWallets(familyId, memberToken);
        assertThat(sharedWallets).hasSize(1);
        assertThat(sharedWallets.get(0).get("businessName")).isEqualTo("Habib Salon");
        assertThat(((Number) sharedWallets.get(0).get("walletOwnerUserId")).longValue()).isEqualTo(ownerUserId);

        assertThat(replacePermissions(
                familyId, familyMemberId, List.of(habibWalletId, carWashWalletId), ownerToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(familyWallets(familyId, memberToken))
                .extracting(wallet -> wallet.get("walletAccountId"))
                .containsExactlyInAnyOrder(habibWalletId, carWashWalletId);

        assertThat(replacePermissions(familyId, familyMemberId, List.of(), ownerToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(familyWallets(familyId, memberToken)).isEmpty();
        assertThat(balance(ownerUserId, habib.merchantId())).isEqualByComparingTo("100.0000");
        assertThat(balance(ownerUserId, carWash.merchantId())).isEqualByComparingTo("200.0000");
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts WHERE customer_id = ?",
                memberUserId)).isZero();
    }

    private ResponseEntity<Map<String, Object>> replacePermissions(
            long familyId, long familyMemberId, List<Long> walletAccountIds, String ownerToken) {
        return send("PUT",
                "/api/v1/customers/families/" + familyId + "/members/" + familyMemberId
                        + "/wallet-permissions",
                Map.of("walletAccountIds", walletAccountIds),
                ownerToken);
    }

    private List<Map<String, Object>> familyWallets(long familyId, String token) {
        ResponseEntity<Map<String, Object>> response = get(
                "/api/v1/customers/wallet-accounts?cust_family_id=" + familyId, token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> wallets = (List<Map<String, Object>>) data(response);
        return wallets;
    }

    private long createFamily(long ownerUserId) throws SQLException {
        update("INSERT INTO app.customer_families (name, owner_user_id, status) "
                + "VALUES ('Wallet Permission Family', ?, 'ACTIVE')", ownerUserId);
        return queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);
    }

    private ApprovedMerchant approvedMerchant(String businessName) {
        Map<String, Object> registration = signUpMerchant(randomMobile(), businessName);
        long merchantId = merchantIdOf(registration);
        assertThat(setMerchantStatus(merchantId, "ACTIVE", adminToken()).getStatusCode()).isEqualTo(HttpStatus.OK);
        return new ApprovedMerchant(merchantId, tokenOf(registration));
    }

    private ResponseEntity<Map<String, Object>> topUp(
            ApprovedMerchant merchant, long customerUserId, String amount) {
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

    private static long walletId(long customerUserId, long merchantId) throws SQLException {
        return queryLong("SELECT id FROM app.customer_wallet_accounts WHERE customer_id = ? AND merchant_id = ?",
                customerUserId, merchantId);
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
