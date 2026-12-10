package com.merchantplatform.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.merchantplatform.support.AbstractPostgresIT;

/**
 * {@code app.merchant.auto-approve=true}: a new merchant is ACTIVE at once, with its wallet, and the owner can
 * add staff without any admin step.
 */
class MerchantAutoApproveIT extends AbstractPostgresIT {

    @DynamicPropertySource
    static void autoApprove(DynamicPropertyRegistry registry) {
        registry.add("app.merchant.auto-approve", () -> "true");
    }

    @Test
    @SuppressWarnings("unchecked")
    void newMerchantIsActiveWithWalletAndAddressCoordinates() throws SQLException {
        Map<String, Object> registration = signUpMerchant(randomMobile(), "Instant Salon");
        long merchantId = merchantIdOf(registration);

        Map<String, Object> merchant = (Map<String, Object>) registration.get("merchant");
        assertThat(merchant.get("status")).isEqualTo("ACTIVE");
        Map<String, Object> address = (Map<String, Object>) merchant.get("primaryAddress");
        assertThat(address.get("latitude").toString()).isEqualTo("18.5204303");
        assertThat(address.get("longitude").toString()).isEqualTo("73.8567437");

        assertThat(queryLong("SELECT count(*) FROM app.merchants WHERE id = ? AND status = 'ACTIVE'", merchantId))
                .isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallets WHERE merchant_id = ? AND status = 'ACTIVE'",
                merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_addresses WHERE merchant_id = ? "
                + "AND latitude = 18.5204303 AND longitude = 73.8567437", merchantId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.audit_logs WHERE merchant_id = ? "
                + "AND action = 'MERCHANT_STATUS_CHANGED'", merchantId)).isEqualTo(1);

        ResponseEntity<Map<String, Object>> added = send("POST", "/api/v1/merchants/" + merchantId + "/staff",
                Map.of("mobileNumber", randomMobile(), "firstName", "Cashier", "pin", "1234",
                        "role", "MERCHANT_CASHIER"),
                tokenOf(registration));
        assertThat(added.getStatusCode().value()).isEqualTo(201);
    }
}
