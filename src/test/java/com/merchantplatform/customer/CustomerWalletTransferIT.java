package com.merchantplatform.customer;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.merchantplatform.support.AbstractPostgresIT;

class CustomerWalletTransferIT extends AbstractPostgresIT {

    private static final String REGISTRATION_PIN = "1234";

    @Test
    void familyMemberCanPayOnlyFromExplicitlySharedMerchantWallet() throws SQLException {
        ApprovedMerchant carWash = approvedMerchant("Family Car Wash");
        ApprovedMerchant salon = approvedMerchant("Family Salon");
        Customer owner = customer("Family Wallet Owner");
        Customer member = customer("Family Wallet Member");
        topUp(carWash, owner.userId(), "50.0000");
        topUp(salon, owner.userId(), "50.0000");
        topUp(carWash, member.userId(), "5.0000");
        topUp(salon, member.userId(), "5.0000");

        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", owner.userId());
        long ownerCarWashWalletId = queryLong("SELECT id FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", owner.userId(), carWash.id());
        long ownerSalonWalletId = queryLong("SELECT id FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", owner.userId(), salon.id());
        long memberCarWashWalletId = queryLong("SELECT id FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", member.userId(), carWash.id());
        long memberSalonWalletId = queryLong("SELECT id FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", member.userId(), salon.id());
        assertThat(update("INSERT INTO app.merchant_staff "
                + "(id, merchant_id, user_id, role, status) "
                + "VALUES (nextval('app.merchant_staff_id_seq'), ?, ?, 'MERCHANT_CASHIER', 'ACTIVE')",
                carWash.id(), member.userId())).isEqualTo(1);
        long cashierStaffId = queryLong("SELECT id FROM app.merchant_staff WHERE merchant_id = ? AND user_id = ?",
                carWash.id(), member.userId());

        ResponseEntity<Map<String, Object>> addMember = send(
                "POST", "/api/v1/customers/families/" + familyId + "/members",
                Map.of("members", List.of(Map.of(
                        "name", "Family Wallet Member",
                        "mobNo", member.mobile(),
                        "relation", "Sibling"))),
                owner.token());
        assertThat(addMember.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> invitationResults = (List<Map<String, Object>>) data(addMember);
        long invitationId = ((Number) invitationResults.get(0).get("invitationId")).longValue();
        assertThat(invitationResults.get(0).get("status")).isEqualTo("PENDING");
        assertThat(transfer(carWash.id(), UUID.randomUUID(), "1.0000", "INR",
                member.token(), ownerCarWashWalletId).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + invitationId + "/accept", null, member.token()).getStatusCode()).isEqualTo(HttpStatus.OK);
        long familyMemberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, member.userId());
        assertThat(send("PUT", "/api/v1/customers/families/" + familyId
                        + "/members/" + familyMemberId + "/wallet-permissions",
                Map.of("walletAccountIds", List.of(ownerCarWashWalletId)), owner.token())
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        Customer secondOwner = customer("Second Family Owner");
        topUp(carWash, secondOwner.userId(), "30.0000");
        long secondFamilyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?",
                secondOwner.userId());
        ResponseEntity<Map<String, Object>> secondInvitation = send(
                "POST", "/api/v1/customers/families/me/members",
                Map.of("members", List.of(Map.of(
                        "name", "Family Wallet Member",
                        "mobNo", member.mobile(),
                        "relation", "Sibling"))),
                secondOwner.token());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> secondInvitationResults =
                (List<Map<String, Object>>) data(secondInvitation);
        long secondInvitationId =
                ((Number) secondInvitationResults.get(0).get("invitationId")).longValue();
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + secondInvitationId + "/accept", null, member.token()).getStatusCode()).isEqualTo(HttpStatus.OK);
        long secondFamilyMemberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", secondFamilyId, member.userId());
        long secondOwnerCarWashWalletId = queryLong("SELECT id FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", secondOwner.userId(), carWash.id());
        assertThat(send("PUT", "/api/v1/customers/families/" + secondFamilyId
                        + "/members/" + secondFamilyMemberId + "/wallet-permissions",
                Map.of("walletAccountIds", List.of(secondOwnerCarWashWalletId)), secondOwner.token())
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> visibility = get(
                "/api/v1/customers/wallet-visibility", member.token());
        assertThat(visibility.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> visibleWallets = (List<Map<String, Object>>) data(visibility);
        assertThat(visibleWallets).anySatisfy(wallet -> {
            assertThat(((Number) wallet.get("walletAccountId")).longValue()).isEqualTo(ownerCarWashWalletId);
            assertThat(wallet.get("walletView")).isEqualTo("MEMBER_FAMILY");
        });
        assertThat(visibleWallets).noneMatch(wallet ->
                ((Number) wallet.get("walletOwnerUserId")).longValue() == owner.userId()
                        && ((Number) wallet.get("walletAccountId")).longValue() == ownerSalonWalletId);

        Map<String, Object> accessibleWallets = data(get("/api/v1/customers/me/wallets", member.token()));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> individualWallets =
                (List<Map<String, Object>>) accessibleWallets.get("individualWallets");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> familyWallets =
                (List<Map<String, Object>>) accessibleWallets.get("familyWallets");
        assertThat(individualWallets).hasSize(2).allSatisfy(wallet -> {
            assertThat(wallet.get("walletOwnerId")).isEqualTo(member.userId());
            assertThat(wallet.get("walletOwnerName")).isEqualTo("Family Wallet Member");
            assertThat(wallet.get("walletType")).isEqualTo("OWN");
        });
        assertThat(familyWallets).hasSize(2).allSatisfy(wallet -> {
            assertThat(wallet.get("walletType")).isEqualTo("FAMILY");
            assertThat(wallet.get("merchantName")).isEqualTo("Family Car Wash");
        });
        assertThat(familyWallets).anySatisfy(wallet -> {
            assertThat(wallet.get("walletOwnerId")).isEqualTo(owner.userId());
            assertThat(wallet.get("walletOwnerName")).isEqualTo("Family Wallet Owner");
            assertThat(wallet.get("familyName")).isEqualTo("Family Wallet Owner's Family");
        });
        assertThat(familyWallets).anySatisfy(wallet -> {
            assertThat(wallet.get("walletOwnerId")).isEqualTo(secondOwner.userId());
            assertThat(wallet.get("walletOwnerName")).isEqualTo("Second Family Owner");
            assertThat(wallet.get("familyName")).isEqualTo("Second Family Owner's Family");
        });
        ResponseEntity<Map<String, Object>> merchantWalletResponse = get(
                "/api/v1/customers/me/wallets/merchants/" + carWash.id(), member.token());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> merchantWallets =
                (List<Map<String, Object>>) data(merchantWalletResponse);
        assertThat(merchantWallets).hasSize(3);
        assertThat(merchantWallets).allSatisfy(wallet ->
                assertThat(wallet.get("merchantId")).isEqualTo(carWash.id()));
        assertThat(merchantWallets).anySatisfy(wallet -> {
            assertThat(wallet.get("walletType")).isEqualTo("INDIVIDUAL");
            assertThat(wallet.get("walletOwnerUserId")).isEqualTo(member.userId());
            assertThat(wallet.get("customerFamilyId")).isNull();
        });
        assertThat(merchantWallets).anySatisfy(wallet -> {
            assertThat(wallet.get("walletType")).isEqualTo("FAMILY");
            assertThat(wallet.get("walletAccountId")).isEqualTo(ownerCarWashWalletId);
            assertThat(wallet.get("walletOwnerUserId")).isEqualTo(owner.userId());
            assertThat(wallet.get("customerFamilyId")).isEqualTo(familyId);
            assertThat(wallet.get("familyName")).isEqualTo("Family Wallet Owner's Family");
        });
        assertThat(merchantWallets).anySatisfy(wallet -> {
            assertThat(wallet.get("walletType")).isEqualTo("FAMILY");
            assertThat(wallet.get("walletAccountId")).isEqualTo(secondOwnerCarWashWalletId);
            assertThat(wallet.get("walletOwnerUserId")).isEqualTo(secondOwner.userId());
            assertThat(wallet.get("customerFamilyId")).isEqualTo(secondFamilyId);
            assertThat(wallet.get("familyName")).isEqualTo("Second Family Owner's Family");
        });
        ResponseEntity<Map<String, Object>> salonWalletResponse = get(
                "/api/v1/customers/me/wallets/merchants/" + salon.id(), member.token());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> salonWallets =
                (List<Map<String, Object>>) data(salonWalletResponse);
        assertThat(salonWallets).singleElement().satisfies(wallet -> {
            assertThat(wallet.get("merchantId")).isEqualTo(salon.id());
            assertThat(wallet.get("walletType")).isEqualTo("INDIVIDUAL");
            assertThat(wallet.get("walletOwnerUserId")).isEqualTo(member.userId());
        });
        Map<String, Object> ownerAccessibleWallets =
                data(get("/api/v1/customers/me/wallets", owner.token()));
        assertThat((List<?>) ownerAccessibleWallets.get("familyWallets")).isEmpty();

        BigDecimal ownerCarWashBefore = balance("SELECT balance FROM app.customer_wallet_accounts WHERE id = ?",
                ownerCarWashWalletId);
        BigDecimal memberCarWashBefore = balance("SELECT balance FROM app.customer_wallet_accounts WHERE id = ?",
                memberCarWashWalletId);
        UUID sharedWalletKey = UUID.randomUUID();
        ResponseEntity<Map<String, Object>> familyPayment = transfer(
                carWash.id(), sharedWalletKey, "7.0000", "INR", member.token(),
                ownerCarWashWalletId, cashierStaffId);
        assertThat(familyPayment.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> familyResult = data(familyPayment);
        assertThat(transfer(carWash.id(), sharedWalletKey, "7.0000", "INR",
                member.token(), ownerCarWashWalletId, cashierStaffId).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(transfer(carWash.id(), sharedWalletKey, "7.0000", "INR",
                member.token(), ownerCarWashWalletId).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(transfer(carWash.id(), sharedWalletKey, "7.0000", "INR",
                member.token(), memberCarWashWalletId).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(((Number) familyResult.get("customerWalletId")).longValue()).isEqualTo(ownerCarWashWalletId);
        assertThat(((Number) familyResult.get("walletOwnerUserId")).longValue()).isEqualTo(owner.userId());
        assertThat(((Number) familyResult.get("performedByUserId")).longValue()).isEqualTo(member.userId());
        assertThat(((Number) familyResult.get("staffId")).longValue()).isEqualTo(cashierStaffId);
        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts WHERE id = ?", ownerCarWashWalletId))
                .isEqualByComparingTo(ownerCarWashBefore.subtract(new BigDecimal("7.0000")));
        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts WHERE id = ?", memberCarWashWalletId))
                .isEqualByComparingTo(memberCarWashBefore);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE transaction_number = ? AND merchant_account_id = ? AND performed_by_user_id = ? "
                + "AND staff_id = ?",
                familyResult.get("transactionNumber"), ownerCarWashWalletId, member.userId(), cashierStaffId))
                .isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE transaction_number = ? AND reference_id = ? AND performed_by_user_id = ? AND staff_id = ?",
                familyResult.get("transactionNumber"), ownerCarWashWalletId, member.userId(), cashierStaffId))
                .isEqualTo(1);
        ResponseEntity<Map<String, Object>> memberHistory = get("/api/v1/me/wallet/transactions", member.token());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> memberHistoryRows =
                (List<Map<String, Object>>) data(memberHistory).get("content");
        assertThat(memberHistoryRows).anySatisfy(transaction -> {
            assertThat(transaction.get("transactionNumber")).isEqualTo(familyResult.get("transactionNumber"));
            assertThat(transaction.get("transactionType")).isEqualTo("PAYMENT");
            assertThat(((Number) transaction.get("customerWalletId")).longValue()).isEqualTo(ownerCarWashWalletId);
            assertThat(((Number) transaction.get("walletOwnerUserId")).longValue()).isEqualTo(owner.userId());
            assertThat(((Number) transaction.get("performedByUserId")).longValue()).isEqualTo(member.userId());
            assertThat(((Number) transaction.get("staffId")).longValue()).isEqualTo(cashierStaffId);
            assertThat(transaction.get("staffName")).isEqualTo("Family Wallet Member");
            assertThat(transaction.get("description"))
                    .isEqualTo("Payment of \u20B97 made using Family Wallet Owner's wallet");
        });
        ResponseEntity<Map<String, Object>> ownerHistory = get("/api/v1/me/wallet/transactions", owner.token());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> ownerHistoryRows =
                (List<Map<String, Object>>) data(ownerHistory).get("content");
        assertThat(ownerHistoryRows).anySatisfy(transaction -> {
            assertThat(transaction.get("transactionNumber")).isEqualTo(familyResult.get("transactionNumber"));
            assertThat(transaction.get("transactionType")).isEqualTo("PAYMENT");
            assertThat(((Number) transaction.get("performedByUserId")).longValue()).isEqualTo(member.userId());
            assertThat(transaction.get("description"))
                    .isEqualTo("\u20B97 payment made by Family Wallet Member using your wallet");
        });
        ResponseEntity<Map<String, Object>> merchantHistory = get(
                "/api/v1/merchants/" + carWash.id() + "/wallet/transactions", carWash.token());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> merchantHistoryRows =
                (List<Map<String, Object>>) data(merchantHistory).get("content");
        assertThat(merchantHistoryRows).anySatisfy(transaction -> {
            assertThat(transaction.get("transactionNumber")).isEqualTo(familyResult.get("transactionNumber"));
            assertThat(transaction.get("transactionType")).isEqualTo("PAYMENT");
            assertThat(transaction.get("customerName")).isEqualTo("Family Wallet Member");
            assertThat(transaction.get("performedByName")).isEqualTo("Family Wallet Member");
            assertThat(transaction.get("walletOwnerName")).isEqualTo("Family Wallet Owner");
            assertThat(((Number) transaction.get("staffId")).longValue()).isEqualTo(cashierStaffId);
            assertThat(transaction.get("staffName")).isEqualTo("Family Wallet Member");
            assertThat(((Number) transaction.get("walletOwnerUserId")).longValue()).isEqualTo(owner.userId());
            assertThat(transaction.get("description"))
                    .isEqualTo("Payment made by Family Wallet Member using Family Wallet Owner's family wallet");
        });
        ResponseEntity<Map<String, Object>> transferDetails = get(
                "/api/v1/me/wallet/transfers/" + familyResult.get("transactionNumber"), member.token());
        assertThat(transferDetails.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(((Number) data(transferDetails).get("walletOwnerUserId")).longValue()).isEqualTo(owner.userId());

        assertThat(update("UPDATE app.merchant_staff SET status = 'INACTIVE' WHERE id = ?", cashierStaffId))
                .isEqualTo(1);
        assertThat(transfer(carWash.id(), UUID.randomUUID(), "1.0000", "INR",
                member.token(), ownerCarWashWalletId, cashierStaffId).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(transfer(salon.id(), UUID.randomUUID(), "1.0000", "INR",
                member.token(), ownerSalonWalletId).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(transfer(salon.id(), UUID.randomUUID(), "1.0000", "INR",
                member.token(), memberSalonWalletId, cashierStaffId).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(transfer(salon.id(), UUID.randomUUID(), "1.0000", "INR",
                member.token(), memberSalonWalletId).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void transferDebitsCustomerAndCreditsMerchantWithPairedLedgerEntries() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Send Money Merchant");
        Customer customer = customer("Transfer Customer");
        topUp(merchant, customer.userId(), "20.0000");
        BigDecimal merchantBalanceBefore = balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.id());
        UUID key = UUID.randomUUID();

        ResponseEntity<Map<String, Object>> response = transfer(merchant.id(), key, "7.2500", "INR",
                customer.token());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> result = data(response);
        assertThat(((Number) result.get("merchantId")).longValue()).isEqualTo(merchant.id());
        assertThat(result).containsEntry("customerTransactionType", "DEBIT")
                .containsEntry("merchantTransactionType", "CREDIT")
                .containsEntry("status", "SUCCESS")
                .containsEntry("paymentMethod", "WALLET")
                .containsEntry("currency", "INR");
        assertThat(new BigDecimal(result.get("customerBalanceBefore").toString())).isEqualByComparingTo("20");
        assertThat(new BigDecimal(result.get("customerBalanceAfter").toString())).isEqualByComparingTo("12.75");
        assertThat(new BigDecimal(result.get("merchantBalanceBefore").toString()))
                .isEqualByComparingTo(merchantBalanceBefore);
        assertThat(new BigDecimal(result.get("merchantBalanceAfter").toString()))
                .isEqualByComparingTo(merchantBalanceBefore.subtract(new BigDecimal("7.2500")));

        String transactionNumber = result.get("transactionNumber").toString();
        assertThat(transactionNumber).startsWith("WLT-" + merchant.id() + "-" + customer.userId() + "-");
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions c "
                + "JOIN app.merchant_wallet_transactions m USING (transaction_number) "
                + "WHERE c.transaction_number = ? AND c.transaction_type = 'DEBIT' "
                + "AND m.transaction_type = 'CREDIT' AND c.amount = m.amount "
                + "AND c.performed_by_user_id = m.performed_by_user_id "
                + "AND c.reference_type = 'CUSTOMER_MERCHANT_TRANSFER' "
                + "AND m.reference_type = 'CUSTOMER_MERCHANT_TRANSFER' "
                + "AND c.status = 'SUCCESS' AND m.status = 'SUCCESS' "
                + "AND m.payment_method = 'WALLET' AND c.idempotency_key = ? AND m.idempotency_key = ?",
                transactionNumber, key, key)).isEqualTo(1);
        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo("12.7500");
        assertThat(balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo(merchantBalanceBefore.subtract(new BigDecimal("7.2500")));
        assertThat(balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo("7.2500");

        ResponseEntity<Map<String, Object>> details = get("/api/v1/me/wallet/transfers/" + transactionNumber,
                customer.token());
        assertThat(details.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(details)).containsEntry("transactionNumber", transactionNumber)
                .containsEntry("customerTransactionType", "DEBIT");
    }

    @Test
    void merchantDashboardSummarizesCustomersWalletAndSalesSeparatelyFromTopUps() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Dashboard Merchant");
        Customer customer = customer("Dashboard Customer");
        topUp(merchant, customer.userId(), "20.0000");
        ResponseEntity<Map<String, Object>> transfer = transfer(merchant.id(), UUID.randomUUID(),
                "6.5000", "INR", customer.token());
        assertThat(transfer.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> summary = get(
                "/api/v1/merchants/" + merchant.id() + "/dashboard/summary", merchant.token());
        assertThat(summary.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(summary)).containsEntry("totalCustomerCount", 1)
                .containsEntry("currency", "INR");
        assertThat(new BigDecimal(data(summary).get("walletBalance").toString())).isEqualByComparingTo("13.5000");
        assertThat(new BigDecimal(data(summary).get("totalSales").toString())).isEqualByComparingTo("6.5000");
        assertThat(get("/api/v1/merchants/" + merchant.id() + "/dashboard/summary", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        ResponseEntity<Map<String, Object>> sales = get(
                "/api/v1/merchants/" + merchant.id() + "/dashboard/sales?date=" + today,
                merchant.token());
        assertThat(sales.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> report = data(sales);
        assertThat(new BigDecimal(report.get("totalSales").toString())).isEqualByComparingTo("6.5000");
        assertThat(((Number) report.get("transactionCount")).longValue()).isEqualTo(1);
        assertThat(((java.util.List<?>) report.get("dailySales"))).hasSize(1);
        assertThat(report).doesNotContainKey("transactions");

        ResponseEntity<Map<String, Object>> invalidRange = get(
                "/api/v1/merchants/" + merchant.id()
                        + "/dashboard/sales?fromDate=2026-12-08&toDate=2026-12-07",
                merchant.token());
        assertThat(invalidRange.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void idempotentRetryReturnsOriginalTransferAndRejectsChangedRequest() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Idempotent Transfer Merchant");
        ApprovedMerchant otherMerchant = approvedMerchant("Different Idempotency Merchant");
        Customer customer = customer("Idempotent Customer");
        topUp(merchant, customer.userId(), "15.0000");
        topUp(otherMerchant, customer.userId(), "15.0000");
        UUID key = UUID.randomUUID();

        ResponseEntity<Map<String, Object>> first = transfer(merchant.id(), key, "4.0000", "INR", customer.token());
        ResponseEntity<Map<String, Object>> replay = transfer(merchant.id(), key, "4.0000", "INR", customer.token());
        ResponseEntity<Map<String, Object>> changed = transfer(merchant.id(), key, "5.0000", "INR", customer.token());
        ResponseEntity<Map<String, Object>> changedMerchant = transfer(
                otherMerchant.id(), key, "4.0000", "INR", customer.token());

        assertThat(first.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(replay.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(replay).get("transactionNumber")).isEqualTo(data(first).get("transactionNumber"));
        assertThat(changed.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(changedMerchant.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo("11.0000");
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions "
                + "WHERE performed_by_user_id = ? AND idempotency_key = ?", customer.userId(), key)).isEqualTo(1);
    }

    @Test
    void insufficientBalanceAndCurrencyMismatchLeaveBothWalletsUnchanged() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Transfer Validation Merchant");
        Customer customer = customer("Transfer Validation Customer");
        topUp(merchant, customer.userId(), "3.0000");
        BigDecimal customerBefore = balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id());
        BigDecimal merchantBefore = balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.id());

        ResponseEntity<Map<String, Object>> insufficient = transfer(merchant.id(), UUID.randomUUID(),
                "4.0000", "INR", customer.token());
        ResponseEntity<Map<String, Object>> wrongCurrency = transfer(merchant.id(), UUID.randomUUID(),
                "1.0000", "USD", customer.token());

        assertThat(insufficient.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(wrongCurrency.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo(customerBefore);
        assertThat(balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo(merchantBefore);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND reference_type = 'CUSTOMER_MERCHANT_TRANSFER'", customer.userId())).isZero();

        assertThat(update("UPDATE app.merchant_wallets SET wallet_balance = 0 WHERE merchant_id = ?",
                merchant.id())).isEqualTo(1);
        ResponseEntity<Map<String, Object>> insufficientMerchant = transfer(merchant.id(), UUID.randomUUID(),
                "1.0000", "INR", customer.token());
        assertThat(insufficientMerchant.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo(customerBefore);
        assertThat(balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo("0");
        assertThat(balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo("0");
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND reference_type = 'CUSTOMER_MERCHANT_TRANSFER'", customer.userId())).isZero();
    }

    @Test
    void concurrentRequestsWithSameKeyCreateOnlyOneTransfer() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Concurrent Idempotency Merchant");
        Customer customer = customer("Concurrent Idempotency Customer");
        topUp(merchant, customer.userId(), "20.0000");
        UUID key = UUID.randomUUID();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<ResponseEntity<Map<String, Object>>> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transfer(merchant.id(), key, "6.0000", "INR", customer.token());
            });
            Future<ResponseEntity<Map<String, Object>>> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transfer(merchant.id(), key, "6.0000", "INR", customer.token());
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            ResponseEntity<Map<String, Object>> firstResult = first.get(30, TimeUnit.SECONDS);
            ResponseEntity<Map<String, Object>> secondResult = second.get(30, TimeUnit.SECONDS);
            assertThat(firstResult.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(secondResult.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(data(firstResult).get("transactionNumber"))
                    .isEqualTo(data(secondResult).get("transactionNumber"));
        } finally {
            executor.shutdownNow();
        }

        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo("14.0000");
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND idempotency_key = ?", customer.userId(), key)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND idempotency_key = ?", customer.userId(), key)).isEqualTo(1);
    }

    @Test
    void concurrentTransfersCannotOverspendCustomerWallet() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Concurrent Balance Merchant");
        Customer customer = customer("Concurrent Balance Customer");
        topUp(merchant, customer.userId(), "10.0000");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<ResponseEntity<Map<String, Object>>> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transfer(merchant.id(), UUID.randomUUID(), "7.0000", "INR", customer.token());
            });
            Future<ResponseEntity<Map<String, Object>>> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transfer(merchant.id(), UUID.randomUUID(), "7.0000", "INR", customer.token());
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            var statuses = java.util.List.of(first.get(30, TimeUnit.SECONDS).getStatusCode(),
                    second.get(30, TimeUnit.SECONDS).getStatusCode());
            assertThat(statuses).containsExactlyInAnyOrder(HttpStatus.OK, HttpStatus.CONFLICT);
        } finally {
            executor.shutdownNow();
        }

        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo("3.0000");
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND reference_type = 'CUSTOMER_MERCHANT_TRANSFER'", customer.userId())).isEqualTo(1);
    }

    @Test
    void concurrentCustomersCreditTheSameMerchantWithoutLosingBalanceUpdates() throws Exception {
        ApprovedMerchant merchant = approvedMerchant("Concurrent Merchant Credit");
        Customer firstCustomer = customer("First Concurrent Sender");
        Customer secondCustomer = customer("Second Concurrent Sender");
        topUp(merchant, firstCustomer.userId(), "10.0000");
        topUp(merchant, secondCustomer.userId(), "10.0000");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<ResponseEntity<Map<String, Object>>> first = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transfer(merchant.id(), UUID.randomUUID(), "4.0000", "INR", firstCustomer.token());
            });
            Future<ResponseEntity<Map<String, Object>>> second = executor.submit(() -> {
                ready.countDown();
                start.await();
                return transfer(merchant.id(), UUID.randomUUID(), "6.0000", "INR", secondCustomer.token());
            });
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            assertThat(first.get(30, TimeUnit.SECONDS).getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(second.get(30, TimeUnit.SECONDS).getStatusCode()).isEqualTo(HttpStatus.OK);
        } finally {
            executor.shutdownNow();
        }

        assertThat(balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo("10.0000");
        assertThat(balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo("10.0000");
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions "
                + "WHERE reference_type = 'CUSTOMER_MERCHANT_TRANSFER' AND merchant_wallet_id = "
                + "(SELECT id FROM app.merchant_wallets WHERE merchant_id = ?) "
                + "AND balance_after = balance_before - amount", merchant.id())).isEqualTo(2);
    }

    @Test
    void rollbackWhenMerchantLedgerInsertFails() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Rollback Transfer Merchant");
        Customer customer = customer("Rollback Transfer Customer");
        topUp(merchant, customer.userId(), "9.0000");
        BigDecimal customerBefore = balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id());
        BigDecimal merchantBefore = balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.id());
        BigDecimal salesBefore = balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.id());
        createRejectingMerchantLedgerTrigger();

        try {
            ResponseEntity<Map<String, Object>> response = transfer(merchant.id(), UUID.randomUUID(),
                    "2.0000", "INR", customer.token());
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        } finally {
            dropRejectingMerchantLedgerTrigger();
        }

        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo(customerBefore);
        assertThat(balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo(merchantBefore);
        assertThat(balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo(salesBefore);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND reference_type = 'CUSTOMER_MERCHANT_TRANSFER'", customer.userId())).isZero();
    }

    @Test
    void rollbackWhenCustomerLedgerInsertFails() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Customer Ledger Rollback Merchant");
        Customer customer = customer("Customer Ledger Rollback Customer");
        topUp(merchant, customer.userId(), "9.0000");
        BigDecimal customerBefore = balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id());
        BigDecimal merchantBefore = balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.id());
        BigDecimal salesBefore = balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?",
                merchant.id());
        createRejectingCustomerLedgerTrigger();

        try {
            ResponseEntity<Map<String, Object>> response = transfer(merchant.id(), UUID.randomUUID(),
                    "2.0000", "INR", customer.token());
            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        } finally {
            dropRejectingCustomerLedgerTrigger();
        }

        assertThat(balance("SELECT balance FROM app.customer_wallet_accounts "
                + "WHERE customer_id = ? AND merchant_id = ?", customer.userId(), merchant.id()))
                .isEqualByComparingTo(customerBefore);
        assertThat(balance("SELECT wallet_balance FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo(merchantBefore);
        assertThat(balance("SELECT total_sales FROM app.merchant_wallets WHERE merchant_id = ?", merchant.id()))
                .isEqualByComparingTo(salesBefore);
        assertThat(queryLong("SELECT count(*) FROM app.customer_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND reference_type = 'CUSTOMER_MERCHANT_TRANSFER'", customer.userId())).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.merchant_wallet_transactions WHERE performed_by_user_id = ? "
                + "AND reference_type = 'CUSTOMER_MERCHANT_TRANSFER'", customer.userId())).isZero();
    }

    @Test
    void requiresCustomerPermissionAndHidesTransfersFromOtherCustomers() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Transfer Access Merchant");
        Customer customer = customer("Transfer Owner");
        Customer otherCustomer = customer("Different Customer");
        topUp(merchant, customer.userId(), "5.0000");

        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.0000", "INR", merchant.token())
                .getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.0000", "INR", null)
                .getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        Map<String, Object> result = data(transfer(merchant.id(), UUID.randomUUID(),
                "1.0000", "INR", customer.token()));
        assertThat(get("/api/v1/me/wallet/transfers/" + result.get("transactionNumber"), otherCustomer.token())
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsMissingWalletInactiveProfileInactiveMerchantAndInvalidAmount() throws SQLException {
        ApprovedMerchant merchant = approvedMerchant("Transfer Status Merchant");
        Customer customer = customer("Transfer Status Customer");

        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.0000", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        topUp(merchant, customer.userId(), "5.0000");
        assertThat(transfer(merchant.id(), UUID.randomUUID(), "0", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.00001", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(transfer(Long.MAX_VALUE, UUID.randomUUID(), "1.0000", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        assertThat(update("UPDATE app.customer_merchant_customers SET status = 'SUSPENDED' "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.id(), customer.userId())).isEqualTo(1);
        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.0000", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(update("UPDATE app.customer_merchant_customers SET status = 'ACTIVE' "
                + "WHERE merchant_id = ? AND user_id = ?", merchant.id(), customer.userId())).isEqualTo(1);

        assertThat(update("UPDATE app.customers SET status = 'INACTIVE' WHERE user_id = ?", customer.userId()))
                .isEqualTo(1);
        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.0000", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(update("UPDATE app.customers SET status = 'ACTIVE' WHERE user_id = ?", customer.userId()))
                .isEqualTo(1);
        assertThat(update("UPDATE app.merchants SET status = 'SUSPENDED' WHERE id = ?", merchant.id())).isEqualTo(1);
        assertThat(transfer(merchant.id(), UUID.randomUUID(), "1.0000", "INR", customer.token())
                .getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ApprovedMerchant approvedMerchant(String businessName) {
        Map<String, Object> registration = registerMerchant(businessName);
        long merchantId = merchantIdOf(registration);
        assertThat(setMerchantStatus(merchantId, "ACTIVE", adminToken()).getStatusCode()).isEqualTo(HttpStatus.OK);
        return new ApprovedMerchant(merchantId, tokenOf(registration));
    }

    private Customer customer(String firstName) throws SQLException {
        String mobile = randomMobile();
        ResponseEntity<Map<String, Object>> registration = post("/api/v1/auth/register/customer", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "REGISTER"), "password", REGISTRATION_PIN,
                "firstName", firstName));
        assertThat(registration.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String token = (String) data(registration).get("accessToken");
        return new Customer(queryLong("SELECT id FROM app.identity_users WHERE mobile_number = ?",
                "+91" + mobile), token, mobile);
    }

    private Map<String, Object> registerMerchant(String businessName) {
        String mobile = randomMobile();
        ResponseEntity<Map<String, Object>> registration = post("/api/v1/auth/register/merchant", Map.of(
                "mobileNumber", mobile, "otp", otp(mobile, "REGISTER"), "password", REGISTRATION_PIN,
                "firstName", "Owner",
                "business", Map.of("businessName", businessName, "categoryCode", "SALON")));
        assertThat(registration.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return data(registration);
    }

    private void topUp(ApprovedMerchant merchant, long customerUserId, String amount) {
        ResponseEntity<Map<String, Object>> response = client().post()
                .uri("/api/v1/merchants/" + merchant.id() + "/customers/" + customerUserId + "/wallet/top-ups")
                .header("Authorization", "Bearer " + merchant.token())
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(Map.of("amount", new BigDecimal(amount), "paymentMethod", "CASH"))
                .retrieve().onStatus(status -> true, (request, result) -> { }).toEntity(JSON_MAP);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    private ResponseEntity<Map<String, Object>> transfer(Long merchantId, UUID idempotencyKey, String amount,
                                                         String currency, String token) {
        return transfer(merchantId, idempotencyKey, amount, currency, token, null);
    }

    private ResponseEntity<Map<String, Object>> transfer(Long merchantId, UUID idempotencyKey, String amount,
                                                         String currency, String token, Long walletAccountId) {
        return transfer(merchantId, idempotencyKey, amount, currency, token, walletAccountId, null);
    }

    private ResponseEntity<Map<String, Object>> transfer(Long merchantId, UUID idempotencyKey, String amount,
                                                         String currency, String token, Long walletAccountId,
                                                         Long staffId) {
        var spec = client().post()
                .uri("/api/v1/me/wallet/merchants/" + merchantId + "/transfers")
                .header("Idempotency-Key", idempotencyKey.toString());
        if (token != null) {
            spec.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        Map<String, Object> requestBody = new java.util.HashMap<>();
        requestBody.put("amount", new BigDecimal(amount));
        requestBody.put("currency", currency);
        if (walletAccountId != null) {
            requestBody.put("walletAccountId", walletAccountId);
        }
        if (staffId != null) {
            requestBody.put("staffId", staffId);
        }
        return spec.body(requestBody)
                .retrieve().onStatus(status -> true, (request, response) -> { }).toEntity(JSON_MAP);
    }

    private static BigDecimal balance(String sql, Object... params) throws SQLException {
        try (Connection connection = jdbc(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (var result = statement.executeQuery()) {
                result.next();
                return result.getBigDecimal(1);
            }
        }
    }

    private static void createRejectingMerchantLedgerTrigger() throws SQLException {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE OR REPLACE FUNCTION app.reject_customer_transfer_ledger()
                    RETURNS trigger LANGUAGE plpgsql AS $$
                    BEGIN
                        IF NEW.reference_type = 'CUSTOMER_MERCHANT_TRANSFER' THEN
                            RAISE EXCEPTION 'test transfer ledger failure';
                        END IF;
                        RETURN NEW;
                    END;
                    $$
                    """);
            statement.execute("""
                    CREATE TRIGGER reject_customer_transfer_ledger
                    BEFORE INSERT ON app.merchant_wallet_transactions
                    FOR EACH ROW EXECUTE FUNCTION app.reject_customer_transfer_ledger()
                    """);
        }
    }

    private static void dropRejectingMerchantLedgerTrigger() throws SQLException {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TRIGGER IF EXISTS reject_customer_transfer_ledger "
                    + "ON app.merchant_wallet_transactions");
            statement.execute("DROP FUNCTION IF EXISTS app.reject_customer_transfer_ledger()");
        }
    }

    private static void createRejectingCustomerLedgerTrigger() throws SQLException {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE OR REPLACE FUNCTION app.reject_customer_wallet_transfer()
                    RETURNS trigger LANGUAGE plpgsql AS $$
                    BEGIN
                        IF NEW.reference_type = 'CUSTOMER_MERCHANT_TRANSFER' THEN
                            RAISE EXCEPTION 'test customer ledger failure';
                        END IF;
                        RETURN NEW;
                    END;
                    $$
                    """);
            statement.execute("""
                    CREATE TRIGGER reject_customer_wallet_transfer
                    BEFORE INSERT ON app.customer_wallet_transactions
                    FOR EACH ROW EXECUTE FUNCTION app.reject_customer_wallet_transfer()
                    """);
        }
    }

    private static void dropRejectingCustomerLedgerTrigger() throws SQLException {
        try (Connection connection = jdbc(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TRIGGER IF EXISTS reject_customer_wallet_transfer "
                    + "ON app.customer_wallet_transactions");
            statement.execute("DROP FUNCTION IF EXISTS app.reject_customer_wallet_transfer()");
        }
    }

    private record ApprovedMerchant(long id, String token) {
    }

    private record Customer(long userId, String token, String mobile) {
    }
}
