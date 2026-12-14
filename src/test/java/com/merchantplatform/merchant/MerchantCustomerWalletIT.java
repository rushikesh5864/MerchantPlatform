package com.merchantplatform.merchant;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;

class MerchantCustomerWalletIT extends AbstractPostgresIT {

    private static final String REGISTRATION_PIN = "1234";

    @Test
    void firstAndRepeatedTopUpsCreditTheSamePairWalletAndBothLedgers() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Top-up Salon");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Wallet Customer");
        long customerUserId = customerUserId(customerMobile);

        ResponseEntity<Map<String, Object>> first = topUp(merchant, customerUserId, "10.0000", "CASH");
        ResponseEntity<Map<String, Object>> second = topUp(merchant, customerUserId, "5.2500", "UPI");

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> firstData = data(first);
        Map<String, Object> secondData = data(second);
        assertThat(secondData.get("transactionNumber")).isNotEqualTo(firstData.get("transactionNumber"));
        assertThat(secondData.get("customerWalletId")).isEqualTo(firstData.get("customerWalletId"));
        assertThat(secondData).containsEntry("transactionType", "CREDIT");
        assertThat(new BigDecimal(secondData.get("customerBalanceAfter").toString()))
                .isEqualByComparingTo("15.2500");
        assertThat(new BigDecimal(secondData.get("merchantBalanceAfter").toString()))
                .isEqualByComparingTo("15.2500");

        long walletId = ((Number) firstData.get("customerWalletId")).longValue();
        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.merchantId(), customerUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts "
                + "WHERE id = ? AND merchant_id = ? AND customer_id = ?", walletId, merchant.merchantId(),
                customerUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT (balance * 10000)::bigint FROM app.customer_wallet_accounts WHERE id = ?", walletId))
                .isEqualTo(152500);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.merchantId())).isEqualTo(152500);
        assertThat(queryLong("SELECT total_sales::bigint FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.merchantId())).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE merchant_account_id = ? AND transaction_type = 'CUSTOMER_WALLET_TOP_UP' "
                + "AND performed_by_user_id = "
                + "(SELECT owner_user_id FROM app.merchants WHERE id = ?)", walletId, merchant.merchantId())).isEqualTo(2);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE merchant_wallet_id = (SELECT id FROM app.merchant_wallets WHERE merchant_id = ?) "
                + "AND transaction_type = 'CUSTOMER_WALLET_TOP_UP' "
                + "AND balance_before IS NOT NULL AND balance_after IS NOT NULL",
                merchant.merchantId())).isEqualTo(2);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions c "
                + "JOIN app.merchant_wallet_transactions m USING (transaction_number) "
                + "WHERE c.transaction_number IN (?, ?) "
                + "AND c.transaction_type = 'CUSTOMER_WALLET_TOP_UP' "
                + "AND m.transaction_type = 'CUSTOMER_WALLET_TOP_UP' AND c.amount = m.amount "
                + "AND c.performed_by_user_id = m.performed_by_user_id "
                + "AND c.reference_id = m.reference_id AND m.reference_id = ?",
                firstData.get("transactionNumber"), secondData.get("transactionNumber"), walletId)).isEqualTo(2);
    }

    @Test
    void guestCheckoutCollectsPaymentWithoutCreatingCustomerAccount() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Guest Checkout Salon");
        UUID idempotencyKey = UUID.randomUUID();
        String path = "/api/v1/merchants/" + merchant.merchantId() + "/wallet/guest-checkouts";
        Map<String, Object> checkoutRequest = Map.of(
                "amount", new BigDecimal("1000.00"),
                "paymentMethod", "CASH",
                "description", "Salon service");

        ResponseEntity<Map<String, Object>> first = guestCheckout(
                path, checkoutRequest, merchant.ownerToken(), idempotencyKey);
        ResponseEntity<Map<String, Object>> replay = guestCheckout(
                path, checkoutRequest, merchant.ownerToken(), idempotencyKey);

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> payment = data(first);
        assertThat(payment).containsEntry("guestTransaction", true)
                .containsEntry("status", "SUCCESS")
                .containsEntry("paymentMethod", "CASH")
                .doesNotContainKey("guestMobileNumber");
        assertThat(new BigDecimal(payment.get("merchantBalanceBefore").toString())).isEqualByComparingTo("0");
        assertThat(new BigDecimal(payment.get("merchantBalanceAfter").toString())).isEqualByComparingTo("0");
        assertThat(payment.get("transactionDate")).isNotNull();
        assertThat(data(replay).get("transactionNumber")).isEqualTo(payment.get("transactionNumber"));

        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts WHERE merchant_id = ?",
                merchant.merchantId())).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers WHERE merchant_id = ?",
                merchant.merchantId())).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE transaction_number = ?",
                payment.get("transactionNumber"))).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE reference_type = 'GUEST_CHECKOUT' AND transaction_number = ? "
                + "AND staff_id IS NULL",
                payment.get("transactionNumber"))).isEqualTo(1);
        assertThat(queryLong("SELECT total_sales::bigint FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.merchantId())).isEqualTo(1000);

        Map<String, Object> history = data(get("/api/v1/merchants/" + merchant.merchantId()
                + "/wallet/transactions?transactionType=GUEST_CHECKOUT", merchant.ownerToken()));
        @SuppressWarnings("unchecked")
        Map<String, Object> historyRow = (Map<String, Object>) ((java.util.List<?>) history.get("content")).get(0);
        assertThat(historyRow).containsEntry("guestTransaction", true)
                .containsEntry("customerName", "Guest")
                .doesNotContainKey("guestMobileNumber")
                .containsEntry("status", "SUCCESS")
                .containsEntry("staffId", null);
    }

    @Test
    void guestCheckoutForRegisteredCustomerCreatesWalletAndRecordsBothSides() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Registered Guest Checkout");
        assertThat(update("DELETE FROM app.merchant_wallets WHERE merchant_id = ?", merchant.merchantId()))
                .isEqualTo(1);
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Registered Checkout Customer");
        long customerUserId = customerUserId(customerMobile);
        UUID idempotencyKey = UUID.randomUUID();
        String path = "/api/v1/merchants/" + merchant.merchantId() + "/wallet/guest-checkouts";
        Map<String, Object> checkoutRequest = Map.of(
                "amount", new BigDecimal("45.00"),
                "paymentMethod", "UPI",
                "customerMobileNumber", customerMobile,
                "description", "Registered service payment");

        ResponseEntity<Map<String, Object>> first =
                guestCheckout(path, checkoutRequest, merchant.ownerToken(), idempotencyKey);
        ResponseEntity<Map<String, Object>> replay =
                guestCheckout(path, checkoutRequest, merchant.ownerToken(), idempotencyKey);

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> payment = data(first);
        assertThat(payment).containsEntry("guestTransaction", false)
                .containsEntry("paymentMethod", "UPI")
                .containsEntry("customerUserId", customerUserId);
        assertThat(data(replay).get("transactionNumber")).isEqualTo(payment.get("transactionNumber"));
        long walletId = ((Number) payment.get("customerWalletId")).longValue();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts "
                + "WHERE id = ? AND customer_id = ? AND merchant_id = ?", walletId, customerUserId,
                merchant.merchantId())).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers "
                + "WHERE user_id = ? AND merchant_id = ? AND status = 'ACTIVE'",
                customerUserId, merchant.merchantId())).isEqualTo(1);
        assertThat(queryLong("SELECT (balance * 10000)::bigint FROM app.customer_wallet_accounts WHERE id = ?",
                walletId)).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE reference_type = 'CUSTOMER_GUEST_CHECKOUT' AND merchant_account_id = ? "
                + "AND transaction_number IN (?, ?)", walletId, payment.get("transactionNumber"),
                payment.get("transactionNumber") + "-CREDIT")).isEqualTo(2);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE transaction_number = ? AND transaction_type = 'CREDIT' "
                + "AND balance_before = 0 AND balance_after = 45",
                payment.get("transactionNumber") + "-CREDIT")).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE transaction_number = ? AND transaction_type = 'DEBIT' "
                + "AND balance_before = 45 AND balance_after = 0",
                payment.get("transactionNumber"))).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE transaction_number = ? AND reference_type = 'CUSTOMER_GUEST_CHECKOUT' "
                + "AND transaction_type = 'CREDIT' AND balance_before = 0 AND balance_after = 45",
                payment.get("transactionNumber"))).isEqualTo(1);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchant.merchantId())).isEqualTo(450000);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallets WHERE merchant_id = ? "
                + "AND status = 'ACTIVE'", merchant.merchantId())).isEqualTo(1);
        assertThat(queryLong("SELECT total_sales::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchant.merchantId())).isEqualTo(45);

        Map<String, Object> history = data(get("/api/v1/merchants/" + merchant.merchantId()
                + "/wallet/transactions?transactionType=CUSTOMER_GUEST_CHECKOUT", merchant.ownerToken()));
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> rows =
                (java.util.List<Map<String, Object>>) history.get("content");
        assertThat(rows).singleElement().satisfies(row -> {
            assertThat(row).containsEntry("guestTransaction", false)
                    .containsEntry("customerUserId", customerUserId)
                    .containsEntry("customerName", "Registered Checkout Customer")
                    .containsEntry("customerMobileNumber", "+91" + customerMobile)
                    .containsEntry("paymentMethod", "UPI");
        });
    }

    @Test
    void registeredGuestCheckoutPreservesExistingCustomerWalletBalance() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Existing Registered Guest Checkout");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Existing Balance Customer");
        long customerUserId = customerUserId(customerMobile);
        Map<String, Object> topUp = data(topUp(merchant, customerUserId, "12.5000", "CASH"));
        long walletId = ((Number) topUp.get("customerWalletId")).longValue();
        UUID idempotencyKey = UUID.randomUUID();

        ResponseEntity<Map<String, Object>> response = guestCheckout(
                "/api/v1/merchants/" + merchant.merchantId() + "/wallet/guest-checkouts",
                Map.of("amount", new BigDecimal("7.50"), "paymentMethod", "CASH",
                        "customerMobileNumber", customerMobile),
                merchant.ownerToken(), idempotencyKey);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> payment = data(response);
        assertThat(payment.get("customerWalletId")).isEqualTo(walletId);
        assertThat(new BigDecimal(payment.get("customerBalanceBefore").toString()))
                .isEqualByComparingTo("12.5000");
        assertThat(new BigDecimal(payment.get("customerBalanceAfter").toString()))
                .isEqualByComparingTo("12.5000");
        assertThat(queryLong("SELECT (balance * 10000)::bigint FROM app.customer_wallet_accounts WHERE id = ?",
                walletId)).isEqualTo(125000);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchant.merchantId())).isEqualTo(200000);
    }

    @Test
    void guestCheckoutWithUnknownMobileDoesNotFallBackToGuest() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Unknown Registered Checkout");
        long transactionsBefore = queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE merchant_wallet_id = (SELECT id FROM app.merchant_wallets WHERE merchant_id = ?)",
                merchant.merchantId());

        ResponseEntity<Map<String, Object>> response = guestCheckout(
                "/api/v1/merchants/" + merchant.merchantId() + "/wallet/guest-checkouts",
                Map.of("amount", new BigDecimal("10.00"), "paymentMethod", "CASH",
                        "customerMobileNumber", randomMobile()),
                merchant.ownerToken(), UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE merchant_wallet_id = (SELECT id FROM app.merchant_wallets WHERE merchant_id = ?)",
                merchant.merchantId())).isEqualTo(transactionsBefore);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts WHERE merchant_id = ?",
                merchant.merchantId())).isZero();
    }

    @Test
    void guestCheckoutRecordsStaffAttributionWithoutCustomerMobile() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Guest Staff Checkout Salon");
        String staffMobile = randomMobile();
        ResponseEntity<Map<String, Object>> added = send("POST",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff",
                Map.of("mobileNumber", staffMobile, "firstName", "Cashier",
                        "pin", REGISTRATION_PIN, "role", "MERCHANT_CASHIER"), merchant.ownerToken());
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long staffId = ((Number) data(added).get("staffId")).longValue();
        String staffToken = (String) data(post("/api/v1/auth/login/staff",
                Map.of("mobileNumber", staffMobile, "pin", REGISTRATION_PIN))).get("accessToken");

        ResponseEntity<Map<String, Object>> response = guestCheckout(
                "/api/v1/merchants/" + merchant.merchantId() + "/wallet/guest-checkouts",
                Map.of("amount", new BigDecimal("25.00"), "paymentMethod", "UPI"),
                staffToken, UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> payment = data(response);
        assertThat(payment).containsEntry("guestTransaction", true)
                .containsEntry("staffId", staffId)
                .doesNotContainKey("guestMobileNumber");
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE transaction_number = ? AND reference_type = 'GUEST_CHECKOUT' "
                + "AND staff_id = ?",
                payment.get("transactionNumber"), staffId)).isEqualTo(1);
    }

    @Test
    void customerAndMerchantTransactionHistoryIsFilteredAndPaginated() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("History Salon");
        String customerMobile = randomMobile();
        String customerToken = registerCustomer(customerMobile, "History Customer");
        long customerUserId = customerUserId(customerMobile);

        ResponseEntity<Map<String, Object>> firstTopUp = sendTopUp(merchant, customerUserId,
                Map.of("amount", new BigDecimal("10.0000"), "promotionalBonus", new BigDecimal("2.0000"),
                        "paymentMethod", "CASH"), merchant.ownerToken(), UUID.randomUUID());
        ResponseEntity<Map<String, Object>> secondTopUp = topUp(merchant, customerUserId, "5.0000", "UPI");
        assertThat(firstTopUp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(secondTopUp.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> customerHistory = get(
                "/api/v1/me/wallet/transactions?page=0&size=2", customerToken);
        assertThat(customerHistory.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> customerPage = data(customerHistory);
        assertThat(((Number) customerPage.get("totalElements")).longValue()).isEqualTo(3);
        assertThat(((Number) customerPage.get("totalPages")).intValue()).isEqualTo(2);
        assertThat(((java.util.List<?>) customerPage.get("content"))).hasSize(2);

        ResponseEntity<Map<String, Object>> bonusHistory = get(
                "/api/v1/me/wallet/transactions?transactionType=CUSTOMER_WALLET_PROMOTIONAL_BONUS",
                customerToken);
        assertThat(bonusHistory.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<?, ?> bonus = (Map<?, ?>) ((java.util.List<?>) data(bonusHistory).get("content")).get(0);
        assertThat(bonus.get("referenceType")).isEqualTo("CUSTOMER_WALLET_PROMOTIONAL_BONUS");
        assertThat(bonus.get("transactionType")).isEqualTo("CREDIT");

        ResponseEntity<Map<String, Object>> merchantHistory = get(
                "/api/v1/merchants/" + merchant.merchantId() + "/wallet/transactions?page=0&size=2",
                merchant.ownerToken());
        assertThat(merchantHistory.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> merchantPage = data(merchantHistory);
        assertThat(((Number) merchantPage.get("totalElements")).longValue()).isEqualTo(3);
        Map<?, ?> latestMerchantTransaction = (Map<?, ?>)
                ((java.util.List<?>) merchantPage.get("content")).get(0);
        assertThat(latestMerchantTransaction.get("customerUserId")).isEqualTo(customerUserId);
        assertThat(latestMerchantTransaction.get("customerName")).isEqualTo("History Customer");

        ResponseEntity<Map<String, Object>> invalidRange = get(
                "/api/v1/me/wallet/transactions?fromDate=2026-12-07T12:00:00Z"
                        + "&toDate=2026-12-06T12:00:00Z", customerToken);
        assertThat(invalidRange.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void merchantCustomerListIncludesWalletAndSupportsPaginationAndSorting() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Customer Listing Salon");
        String zoeMobile = randomMobile();
        String amyMobile = randomMobile();
        registerCustomer(zoeMobile, "Zoe Listing");
        registerCustomer(amyMobile, "Amy Listing");
        long zoeUserId = customerUserId(zoeMobile);
        long amyUserId = customerUserId(amyMobile);

        assertThat(topUp(merchant, zoeUserId, "9.0000", "CASH").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(merchant, amyUserId, "4.0000", "UPI").getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> firstPage = get(
                "/api/v1/merchants/" + merchant.merchantId()
                        + "/customers?page=0&size=1&sortBy=name&sortDirection=ASC",
                merchant.ownerToken());
        assertThat(firstPage.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> page = data(firstPage);
        assertThat(((Number) page.get("totalElements")).longValue()).isEqualTo(2);
        assertThat(((Number) page.get("totalPages")).intValue()).isEqualTo(2);
        Map<?, ?> firstCustomer = (Map<?, ?>) ((java.util.List<?>) page.get("content")).get(0);
        assertThat(firstCustomer.get("name")).isEqualTo("Amy Listing");
        assertThat(firstCustomer.get("customerUserId")).isEqualTo(amyUserId);
        assertThat(firstCustomer.get("mobileNumber")).isEqualTo("+91" + amyMobile);
        assertThat(new BigDecimal(firstCustomer.get("walletBalance").toString())).isEqualByComparingTo("4.0000");
        assertThat(firstCustomer.get("registrationDate")).isNotNull();

        ResponseEntity<Map<String, Object>> invalidSort = get(
                "/api/v1/merchants/" + merchant.merchantId() + "/customers?sortBy=unknown",
                merchant.ownerToken());
        assertThat(invalidSort.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ResponseEntity<Map<String, Object>> invalidMerchant = get(
                "/api/v1/merchants/0/customers", merchant.ownerToken());
        assertThat(invalidMerchant.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void promotionalBonusCreatesSeparateCustomerAndMerchantLedgerEntries() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Promotional Top-up");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Promotional Customer");
        long customerUserId = customerUserId(customerMobile);

        ResponseEntity<Map<String, Object>> response = sendTopUp(merchant, customerUserId,
                Map.of("amount", new BigDecimal("500.0000"), "promotionalBonus", new BigDecimal("100.0000"),
                        "paymentMethod", "CASH"), merchant.ownerToken(), UUID.randomUUID());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> responseData = data(response);
        long walletId = ((Number) responseData.get("customerWalletId")).longValue();
        String actualTransactionNumber = (String) responseData.get("transactionNumber");
        String bonusTransactionNumber = (String) responseData.get("promotionalBonusTransactionNumber");
        assertThat(bonusTransactionNumber).isNotEqualTo(actualTransactionNumber);
        assertThat(actualTransactionNumber).startsWith("WLT-" + merchant.merchantId() + "-" + customerUserId + "-");
        assertThat(new BigDecimal(responseData.get("amount").toString())).isEqualByComparingTo("500.0000");
        assertThat(new BigDecimal(responseData.get("promotionalBonus").toString())).isEqualByComparingTo("100.0000");
        assertThat(new BigDecimal(responseData.get("totalCredited").toString())).isEqualByComparingTo("600.0000");
        assertThat(queryLong("SELECT (balance * 10000)::bigint FROM app.customer_wallet_accounts WHERE id = ?",
                walletId)).isEqualTo(6000000);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.merchantId())).isEqualTo(6000000);
        assertThat(queryLong("SELECT total_sales::bigint FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.merchantId())).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE merchant_account_id = ? AND transaction_number = ? AND amount = 500 "
                + "AND balance_before = 0 AND balance_after = 500 "
                + "AND transaction_type = 'CUSTOMER_WALLET_TOP_UP' "
                + "AND transaction_reference_number IS NULL AND expires_at > created_at "
                + "AND expires_at BETWEEN created_at + interval '1 year' - interval '1 second' "
                + "AND created_at + interval '1 year' + interval '1 second' AND created_at IS NOT NULL",
                walletId, actualTransactionNumber)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE merchant_wallet_id = (SELECT id FROM app.merchant_wallets WHERE merchant_id = ?) "
                + "AND transaction_number = ? AND amount = 500 AND balance_before = 0 AND balance_after = 500 "
                + "AND transaction_type = 'CUSTOMER_WALLET_TOP_UP' "
                + "AND transaction_reference_number IS NULL AND expires_at > created_at "
                + "AND expires_at BETWEEN created_at + interval '1 year' - interval '1 second' "
                + "AND created_at + interval '1 year' + interval '1 second' AND created_at IS NOT NULL",
                merchant.merchantId(), actualTransactionNumber)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE merchant_account_id = ? AND transaction_number = ? AND amount = 100 "
                + "AND balance_before = 500 AND balance_after = 600 "
                + "AND transaction_type = 'CUSTOMER_WALLET_PROMOTIONAL_BONUS' "
                + "AND transaction_reference_number = ? AND expires_at > created_at "
                + "AND expires_at BETWEEN created_at + interval '1 year' - interval '1 second' "
                + "AND created_at + interval '1 year' + interval '1 second' AND created_at IS NOT NULL",
                walletId, bonusTransactionNumber, actualTransactionNumber)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE merchant_wallet_id = (SELECT id FROM app.merchant_wallets WHERE merchant_id = ?) "
                + "AND transaction_number = ? AND amount = 100 AND balance_before = 500 AND balance_after = 600 "
                + "AND transaction_type = 'CUSTOMER_WALLET_PROMOTIONAL_BONUS' "
                + "AND transaction_reference_number = ? AND expires_at > created_at "
                + "AND expires_at BETWEEN created_at + interval '1 year' - interval '1 second' "
                + "AND created_at + interval '1 year' + interval '1 second' AND created_at IS NOT NULL",
                merchant.merchantId(), bonusTransactionNumber, actualTransactionNumber)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions c "
                + "JOIN app.merchant_wallet_transactions m USING (transaction_number) "
                + "WHERE c.transaction_number IN (?, ?) AND c.amount = m.amount "
                + "AND c.reference_type = m.reference_type "
                + "AND c.transaction_type = 'CUSTOMER_WALLET_PROMOTIONAL_BONUS' "
                + "AND m.transaction_type = 'CUSTOMER_WALLET_PROMOTIONAL_BONUS' "
                + "AND c.transaction_reference_number = ? AND m.transaction_reference_number = ?",
                actualTransactionNumber, bonusTransactionNumber, actualTransactionNumber,
                actualTransactionNumber)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE transaction_number = ? AND transaction_type = 'CUSTOMER_WALLET_TOP_UP'",
                actualTransactionNumber)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE transaction_number = ? AND transaction_type = 'CUSTOMER_WALLET_TOP_UP'",
                actualTransactionNumber)).isEqualTo(1);
    }

    @Test
    void topUpIdempotencyKeyReplaysMatchingRequestAndRejectsChangedRequest() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Idempotent Top-up");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Idempotent Customer");
        long customerUserId = customerUserId(customerMobile);
        UUID idempotencyKey = UUID.randomUUID();
        Map<String, Object> request = Map.of("amount", new BigDecimal("12.0000"),
                "promotionalBonus", new BigDecimal("3.0000"), "paymentMethod", "UPI");

        ResponseEntity<Map<String, Object>> first = sendTopUp(merchant, customerUserId, request,
                merchant.ownerToken(), idempotencyKey);
        ResponseEntity<Map<String, Object>> repeated = sendTopUp(merchant, customerUserId, request,
                merchant.ownerToken(), idempotencyKey);
        ResponseEntity<Map<String, Object>> changed = sendTopUp(merchant, customerUserId,
                Map.of("amount", new BigDecimal("13.0000"), "promotionalBonus", new BigDecimal("3.0000"),
                        "paymentMethod", "UPI"), merchant.ownerToken(), idempotencyKey);

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(repeated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(repeated).get("transactionNumber")).isEqualTo(data(first).get("transactionNumber"));
        assertThat(data(repeated).get("promotionalBonusTransactionNumber"))
                .isEqualTo(data(first).get("promotionalBonusTransactionNumber"));
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE idempotency_key = ? AND reference_type = 'CUSTOMER_WALLET_TOP_UP'", idempotencyKey))
                .isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE idempotency_key = ?", idempotencyKey)).isEqualTo(1);
        UUID bonusIdempotencyKey = UUID.nameUUIDFromBytes(
                (idempotencyKey + "-BONUS").getBytes(StandardCharsets.UTF_8));
        assertThat(bonusIdempotencyKey).isNotEqualTo(idempotencyKey);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE idempotency_key = ? AND reference_type = 'CUSTOMER_WALLET_PROMOTIONAL_BONUS'",
                bonusIdempotencyKey)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE idempotency_key = ? AND reference_type = 'CUSTOMER_WALLET_PROMOTIONAL_BONUS'",
                bonusIdempotencyKey)).isEqualTo(1);
        assertThat(queryLong("SELECT (balance * 10000)::bigint FROM app.customer_wallet_accounts "
                + "WHERE merchant_id = ? AND customer_id = ?", merchant.merchantId(), customerUserId))
                .isEqualTo(150000);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchant.merchantId())).isEqualTo(150000);
    }

    @Test
    void topUpRequiresAValidIdempotencyKeyHeader() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Idempotency Header");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Header Customer");
        long customerUserId = customerUserId(customerMobile);

        ResponseEntity<Map<String, Object>> missing = send("POST",
                "/api/v1/merchants/" + merchant.merchantId() + "/customers/" + customerUserId
                        + "/wallet/top-ups",
                Map.of("amount", new BigDecimal("1.0000"), "paymentMethod", "CASH"), merchant.ownerToken());
        ResponseEntity<Map<String, Object>> malformed = sendTopUp(merchant, customerUserId,
                Map.of("amount", new BigDecimal("1.0000"), "paymentMethod", "CASH"),
                merchant.ownerToken(), "not-a-uuid");

        assertThat(missing.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(malformed.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void concurrentFirstTopUpsCreateOneAssociationAndWallet() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Concurrent Top-up");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Concurrent Customer");
        long customerUserId = customerUserId(customerMobile);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<ResponseEntity<Map<String, Object>>> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return topUp(merchant, customerUserId, "3.0000", "CASH");
            });
            Future<ResponseEntity<Map<String, Object>>> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return topUp(merchant, customerUserId, "4.0000", "UPI");
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(first.get(30, TimeUnit.SECONDS).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(second.get(30, TimeUnit.SECONDS).getStatusCode()).isEqualTo(HttpStatus.OK);
        } finally {
            executor.shutdownNow();
        }

        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.merchantId(), customerUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts "
                + "WHERE merchant_id = ? AND customer_id = ?", merchant.merchantId(), customerUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT (balance * 10000)::bigint FROM app.customer_wallet_accounts "
                + "WHERE merchant_id = ? AND customer_id = ?", merchant.merchantId(), customerUserId)).isEqualTo(70000);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchant.merchantId())).isEqualTo(70000);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions t "
                + "JOIN app.customer_wallet_accounts w ON w.id = t.merchant_account_id "
                + "WHERE w.merchant_id = ? AND w.customer_id = ?", merchant.merchantId(), customerUserId)).isEqualTo(2);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions t "
                + "JOIN app.merchant_wallets w ON w.id = t.merchant_wallet_id "
                + "WHERE w.merchant_id = ? AND t.transaction_type = 'CUSTOMER_WALLET_TOP_UP'",
                merchant.merchantId())).isEqualTo(2);
        assertThat(queryLong("SELECT total_sales::bigint FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.merchantId())).isZero();
    }

    @Test
    void failedTopUpRollsBackNewAssociationAndWalletWhenMerchantWalletIsMissing() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Missing Merchant Wallet");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Rollback Customer");
        long customerUserId = customerUserId(customerMobile);
        assertThat(update("DELETE FROM app.merchant_wallets WHERE merchant_id = ?", merchant.merchantId())).isEqualTo(1);

        ResponseEntity<Map<String, Object>> response = topUp(merchant, customerUserId, "5.0000", "CASH");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.merchantId(), customerUserId)).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts "
                + "WHERE merchant_id = ? AND customer_id = ?", merchant.merchantId(), customerUserId)).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE performed_by_user_id = (SELECT owner_user_id FROM app.merchants WHERE id = ?)",
                merchant.merchantId())).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE transaction_type = 'CUSTOMER_WALLET_TOP_UP' AND performed_by_user_id = "
                + "(SELECT owner_user_id FROM app.merchants WHERE id = ?)", merchant.merchantId())).isZero();
    }

    @Test
    void rejectsInvalidAmountAndInactiveCustomerWithoutAssociatingThem() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Customer Validation");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Inactive Customer");
        long customerUserId = customerUserId(customerMobile);

        ResponseEntity<Map<String, Object>> invalidAmount = topUp(merchant, customerUserId, "0.0000", "CASH");
        assertThat(invalidAmount.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(update("UPDATE app.customers SET status = 'INACTIVE' WHERE user_id = ?", customerUserId)).isEqualTo(1);
        ResponseEntity<Map<String, Object>> inactiveCustomer = topUp(merchant, customerUserId, "1.0000", "CASH");
        assertThat(inactiveCustomer.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.merchantId(), customerUserId)).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts "
                + "WHERE merchant_id = ? AND customer_id = ?", merchant.merchantId(), customerUserId)).isZero();
    }

    @Test
    void requiresMerchantWalletCreditPermissionAndActiveMembership() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Wallet Permission");
        String customerMobile = randomMobile();
        String customerToken = registerCustomer(customerMobile, "Permission Customer");
        long customerUserId = customerUserId(customerMobile);

        assertThat(topUp(merchant, customerUserId, "1.0000", "CASH", null).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(topUp(merchant, customerUserId, "1.0000", "CASH", customerToken).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        String cashierMobile = randomMobile();
        ResponseEntity<Map<String, Object>> cashierAdded = send("POST",
                "/api/v1/merchants/" + merchant.merchantId() + "/staff",
                Map.of("mobileNumber", cashierMobile, "firstName", "Cashier", "pin", REGISTRATION_PIN,
                        "role", "MERCHANT_CASHIER"), merchant.ownerToken());
        assertThat(cashierAdded.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        ResponseEntity<Map<String, Object>> cashierLogin = signIn("/api/v1/auth/login/staff",
                cashierMobile, REGISTRATION_PIN);
        assertThat(cashierLogin.getStatusCode()).isEqualTo(HttpStatus.OK);
        String cashierToken = (String) data(cashierLogin).get("accessToken");

        assertThat(topUp(merchant, customerUserId, "1.0000", "CASH", cashierToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(queryLong("SELECT count(*) FROM app.customer_merchant_customers "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.merchantId(), customerUserId)).isEqualTo(1);
    }

    @Test
    void customerWalletsAreIsolatedByMerchant() throws SQLException {
        ApprovedMerchant merchantA = approvedMerchant("Merchant A Wallet");
        ApprovedMerchant merchantB = approvedMerchant("Merchant B Wallet");
        String customerMobile = randomMobile();
        registerCustomer(customerMobile, "Shared Customer");
        long customerUserId = customerUserId(customerMobile);

        Map<String, Object> walletA = data(topUp(merchantA, customerUserId, "2.0000", "CASH"));
        Map<String, Object> walletB = data(topUp(merchantB, customerUserId, "7.0000", "UPI"));

        assertThat(walletA.get("customerWalletId")).isNotEqualTo(walletB.get("customerWalletId"));
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id IN (?, ?)", customerUserId, merchantA.merchantId(),
                merchantB.merchantId())).isEqualTo(2);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchantA.merchantId())).isEqualTo(20000);
        assertThat(queryLong("SELECT (wallet_balance * 10000)::bigint FROM app.merchant_wallets "
                + "WHERE merchant_id = ?", merchantB.merchantId())).isEqualTo(70000);
    }

    private ApprovedMerchant approvedMerchant(String businessName) {
        Map<String, Object> registration = registerMerchant(randomMobile(), businessName);
        long merchantId = merchantIdOf(registration);
        assertThat(setMerchantStatus(merchantId, "ACTIVE", adminToken()).getStatusCode()).isEqualTo(HttpStatus.OK);
        return new ApprovedMerchant(merchantId, tokenOf(registration));
    }

    private String registerCustomer(String mobile, String firstName) {
        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/register/customer", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "REGISTER"), "password", REGISTRATION_PIN,
                "firstName", firstName));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return (String) data(response).get("accessToken");
    }

    private Map<String, Object> registerMerchant(String mobile, String businessName) {
        ResponseEntity<Map<String, Object>> response = post("/api/v1/auth/register/merchant", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "REGISTER"), "password", REGISTRATION_PIN,
                "firstName", "Owner", "business", Map.of("businessName", businessName, "categoryCode", "SALON")));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return data(response);
    }

    private long customerUserId(String mobile) throws SQLException {
        return queryLong("SELECT id FROM app.identity_users WHERE mobile_number = ?", "+91" + mobile);
    }

    private ResponseEntity<Map<String, Object>> topUp(ApprovedMerchant merchant, long customerUserId, String amount,
                                                        String paymentMethod) {
        return topUp(merchant, customerUserId, amount, paymentMethod, merchant.ownerToken());
    }

    private ResponseEntity<Map<String, Object>> topUp(ApprovedMerchant merchant, long customerUserId, String amount,
                                                        String paymentMethod, String token) {
        return sendTopUp(merchant, customerUserId,
                Map.of("amount", new BigDecimal(amount), "paymentMethod", paymentMethod),
                token, UUID.randomUUID());
    }

    private ResponseEntity<Map<String, Object>> sendTopUp(ApprovedMerchant merchant, long customerUserId,
                                                            Object body, String token, UUID idempotencyKey) {
        return sendTopUp(merchant, customerUserId, body, token, idempotencyKey.toString());
    }

    private ResponseEntity<Map<String, Object>> sendTopUp(ApprovedMerchant merchant, long customerUserId,
                                                            Object body, String token, String idempotencyKey) {
        return client().post()
                .uri("/api/v1/merchants/" + merchant.merchantId() + "/customers/" + customerUserId
                        + "/wallet/top-ups")
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", idempotencyKey)
                .body(body)
                .retrieve()
                .onStatus(status -> true, (request, response) -> { })
                .toEntity(JSON_MAP);
    }

    private ResponseEntity<Map<String, Object>> guestCheckout(String path, Object body, String token,
                                                                UUID idempotencyKey) {
        return client().post()
                .uri(path)
                .header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", idempotencyKey.toString())
                .body(body)
                .retrieve()
                .onStatus(status -> true, (request, response) -> { })
                .toEntity(JSON_MAP);
    }

    private record ApprovedMerchant(long merchantId, String ownerToken) {
    }
}
