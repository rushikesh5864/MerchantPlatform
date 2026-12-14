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
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.merchantplatform.support.AbstractPostgresIT;
import com.merchantplatform.notification.sms.FamilyInvitationSmsSender;
import com.merchantplatform.notification.sms.SmsDeliveryException;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.doThrow;

class CustomerFamilyIT extends AbstractPostgresIT {

    @MockitoBean
    private FamilyInvitationSmsSender invitationSmsSender;

    @Test
    void registeredCustomerMustAcceptInvitationBeforeJoiningFamily() throws SQLException {
        String ownerMobile = randomMobile();
        String invitedMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Invitation Owner");
        String invitedToken = signUpCustomer(invitedMobile, "Registered Member");
        long ownerUserId = customerUserId(ownerMobile);
        long invitedUserId = customerUserId(invitedMobile);
        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);
        ApprovedMerchant merchant = approvedMerchant("Invitation Wallet Merchant");
        assertThat(topUp(merchant, ownerUserId, "100.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        long ownerWalletId = walletAccountId(ownerUserId, merchant.merchantId());

        ResponseEntity<Map<String, Object>> addResponse = addMember(ownerToken, invitedMobile, "Registered Member");
        assertThat(addResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        verifyNoInteractions(invitationSmsSender);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> addResults = (List<Map<String, Object>>) data(addResponse);
        long invitationId = ((Number) addResults.get(0).get("invitationId")).longValue();
        assertThat(addResults.get(0).get("status")).isEqualTo("PENDING");
        assertThat(addResults.get(0).get("familyMemberId")).isNull();
        assertThat(addResults.get(0).get("customerId")).isNull();
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, invitedUserId)).isZero();
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_invitations "
                + "WHERE id = ? AND mobile_number = ? AND status = 'PENDING' AND invited_user_id = ?",
                invitationId, "+91" + invitedMobile, invitedUserId)).isEqualTo(1);

        ResponseEntity<Map<String, Object>> pendingResponse = get(
                "/api/v1/customers/families/me/invitations", invitedToken);
        assertThat(pendingResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> invitations = (List<Map<String, Object>>) data(pendingResponse);
        assertThat(invitations).singleElement().satisfies(invitation -> {
            assertThat(invitation.get("invitationId")).isEqualTo(invitationId);
            assertThat(invitation.get("customerFamilyId")).isEqualTo(familyId);
            assertThat(invitation.get("familyName")).isEqualTo("Invitation Owner's Family");
            assertThat(invitation.get("ownerUserId")).isEqualTo(ownerUserId);
            assertThat(invitation.get("ownerName")).isEqualTo("Invitation Owner");
            assertThat(invitation.get("ownerMobileNumber")).isEqualTo("+91" + ownerMobile);
            assertThat(invitation.get("status")).isEqualTo("PENDING");
        });
        assertThat(data(get("/api/v1/customers/families/me/memberships", invitedToken)).get("families"))
                .isEqualTo(List.of());
        assertThat(data(get("/api/v1/customers/families/me/joined", ownerToken)).get("families"))
                .isEqualTo(List.of());

        ResponseEntity<Map<String, Object>> acceptResponse = send(
                "POST", "/api/v1/customers/families/me/invitations/" + invitationId + "/accept",
                null, invitedToken);
        assertThat(acceptResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(acceptResponse).get("status")).isEqualTo("ACCEPTED");
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_invitations "
                + "WHERE id = ? AND status = 'ACCEPTED' AND invited_user_id = ?",
                invitationId, customerUserId(invitedMobile))).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ? AND status = 'ACTIVE'",
                familyId, invitedUserId)).isEqualTo(1);
        long memberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, invitedUserId);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_member_wallet_permissions "
                + "WHERE family_member_id = ? AND wallet_account_id = ?", memberId, ownerWalletId)).isZero();
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> families = (List<Map<String, Object>>) data(
                get("/api/v1/customers/families/me/joined", invitedToken)).get("families");
        assertThat(families).singleElement().satisfies(family -> {
            assertThat(family.get("familyId")).isEqualTo(familyId);
            assertThat(family.get("ownerUserId")).isEqualTo(ownerUserId);
            assertThat(family.get("ownerName")).isEqualTo("Invitation Owner");
            assertThat(family.get("status")).isEqualTo("ACTIVE");
            assertThat(family.get("merchantNames")).isEqualTo(List.of());
            assertThat(family).doesNotContainKeys("relation", "ownerMobileNumber", "members");
        });

        String secondOwnerMobile = randomMobile();
        String secondOwnerToken = signUpCustomer(secondOwnerMobile, "Second Family Owner");
        long secondFamilyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?",
                customerUserId(secondOwnerMobile));
        ResponseEntity<Map<String, Object>> secondInvitation = addMember(
                secondOwnerToken, invitedMobile, "Registered Member");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> secondInviteResults = (List<Map<String, Object>>) data(secondInvitation);
        long secondInvitationId = ((Number) secondInviteResults.get(0).get("invitationId")).longValue();
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/" + secondInvitationId + "/accept",
                null, invitedToken).getStatusCode()).isEqualTo(HttpStatus.OK);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> joinedFamilies = (List<Map<String, Object>>) data(
                get("/api/v1/customers/families/me/joined", invitedToken)).get("families");
        assertThat(joinedFamilies).extracting(family -> family.get("familyId"))
                .containsExactly(familyId, secondFamilyId);
    }

    @Test
    void rejectedFamilyInvitationDoesNotCreateMembership() throws SQLException {
        String ownerMobile = randomMobile();
        String invitedMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Rejecting Owner");
        String invitedToken = signUpCustomer(invitedMobile, "Registered Member");
        long ownerUserId = customerUserId(ownerMobile);
        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);
        long invitedUserId = customerUserId(invitedMobile);

        ResponseEntity<Map<String, Object>> addResponse = addMember(ownerToken, invitedMobile, "Future Member");
        assertThat(addResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> addResults = (List<Map<String, Object>>) data(addResponse);
        long invitationId = ((Number) addResults.get(0).get("invitationId")).longValue();

        ResponseEntity<Map<String, Object>> rejectResponse = send(
                "POST", "/api/v1/customers/families/me/invitations/" + invitationId + "/reject",
                null, invitedToken);
        assertThat(rejectResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(rejectResponse).get("status")).isEqualTo("REJECTED");
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_invitations "
                + "WHERE id = ? AND status = 'REJECTED' AND invited_user_id = ?",
                invitationId, invitedUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, invitedUserId))
                .isZero();
        assertThat(data(get("/api/v1/customers/families/me/invitations", invitedToken))).isEqualTo(List.of());
    }

    @Test
    void unregisteredInvitationIsSentAndAssociatedAfterRegistration() throws SQLException {
        String ownerMobile = randomMobile();
        String invitedMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "SMS Invitation Owner");
        long ownerUserId = customerUserId(ownerMobile);
        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);

        ResponseEntity<Map<String, Object>> response =
                addMember(ownerToken, invitedMobile, "Future Member");
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long invitationId = firstInvitationId(response);
        assertThat(firstDataItem(response).get("status")).isEqualTo("PENDING");
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_invitations "
                + "WHERE id = ? AND mobile_number = ? AND invited_user_id IS NULL "
                + "AND status = 'PENDING'", invitationId, "+91" + invitedMobile)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ?", familyId)).isZero();
        verify(invitationSmsSender).send("+91" + invitedMobile, "SMS Invitation Owner");

        ResponseEntity<Map<String, Object>> duplicate =
                addMember(ownerToken, invitedMobile, "Future Member");
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        verify(invitationSmsSender).send("+91" + invitedMobile, "SMS Invitation Owner");

        String invitedToken = signUpCustomer(invitedMobile, "Registered Member");
        long invitedUserId = customerUserId(invitedMobile);
        assertThat(queryLong("SELECT invited_user_id FROM app.customer_family_invitations WHERE id = ?",
                invitationId)).isEqualTo(invitedUserId);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> invitations = (List<Map<String, Object>>) data(
                get("/api/v1/customers/families/me/invitations", invitedToken));
        assertThat(invitations).singleElement().satisfies(invitation ->
                assertThat(invitation.get("invitationId")).isEqualTo(invitationId));
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, invitedUserId)).isZero();

        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + invitationId + "/accept", null, invitedToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ? AND status = 'ACTIVE'",
                familyId, invitedUserId)).isEqualTo(1);
    }

    @Test
    void expiredPendingInvitationCanBeReissued() throws SQLException {
        String ownerMobile = randomMobile();
        String invitedMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Reinvite Owner");

        ResponseEntity<Map<String, Object>> firstInvitation =
                addMember(ownerToken, invitedMobile, "Future Member");
        long firstInvitationId = firstInvitationId(firstInvitation);
        assertThat(firstInvitation.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        update("UPDATE app.customer_family_invitations "
                + "SET expires_at = CURRENT_TIMESTAMP - interval '1 minute' WHERE id = ?", firstInvitationId);

        ResponseEntity<Map<String, Object>> reissued =
                addMember(ownerToken, invitedMobile, "Future Member");

        assertThat(reissued.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_invitations "
                + "WHERE id = ? AND status = 'EXPIRED'", firstInvitationId)).isEqualTo(1);
        verify(invitationSmsSender, times(2)).send("+91" + invitedMobile, "Reinvite Owner");
    }

    @Test
    void smsDeliveryFailureRollsBackUnregisteredInvitation() throws SQLException {
        String ownerToken = signUpCustomer(randomMobile(), "SMS Failure Owner");
        String invitedMobile = randomMobile();
        doThrow(new SmsDeliveryException("MSG91 did not accept the family invitation SMS"))
                .when(invitationSmsSender).send("+91" + invitedMobile, "SMS Failure Owner");

        ResponseEntity<Map<String, Object>> response =
                addMember(ownerToken, invitedMobile, "Future Member");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_invitations "
                + "WHERE mobile_number = ? AND status = 'PENDING'", "+91" + invitedMobile)).isZero();
    }

    @Test
    void familiesRemainIndependentAndShowOwnersLiveMerchantWalletBalances() throws SQLException {
        String ownerAMobile = randomMobile();
        String ownerBMobile = randomMobile();
        String ownerAToken = signUpCustomer(ownerAMobile, "Family Owner A");
        String ownerBToken = signUpCustomer(ownerBMobile, "Family Owner B");
        long ownerAUserId = customerUserId(ownerAMobile);
        long ownerBUserId = customerUserId(ownerBMobile);
        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerAUserId);
        ApprovedMerchant merchant = approvedMerchant("Family Wallet Merchant");

        assertThat(queryLong("SELECT count(*) FROM app.customer_families WHERE owner_user_id = ?",
                ownerAUserId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_families WHERE owner_user_id = ?",
                ownerBUserId)).isEqualTo(1);
        assertThat(topUp(merchant, ownerAUserId, "100.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(merchant, ownerBUserId, "50.0000").getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> ownerAInvitation =
                addMember(ownerAToken, ownerBMobile, "Family Owner B");
        assertThat(ownerAInvitation.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long ownerAInvitationId = firstInvitationId(ownerAInvitation);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = (SELECT id FROM app.customer_families WHERE owner_user_id = ?) "
                + "AND user_id = ? AND status = 'ACTIVE'", ownerAUserId, ownerBUserId)).isZero();
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + ownerAInvitationId + "/accept", null, ownerBToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        long ownerAFamilyMemberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = (SELECT id FROM app.customer_families WHERE owner_user_id = ?) "
                + "AND user_id = ?", ownerAUserId, ownerBUserId);
        List<Map<String, Object>> ownerBViews = walletViews(ownerBToken);
        assertBalance(ownerBViews, "INDIVIDUAL", ownerBUserId, "50.0000");
        assertFamilyWalletCount(ownerBViews, 0);
        assertThat(send("PUT", "/api/v1/customers/families/" + familyId
                        + "/members/" + ownerAFamilyMemberId + "/wallet-permissions",
                Map.of("walletAccountIds", List.of(walletAccountId(ownerAUserId, merchant.merchantId()))),
                ownerAToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertBalance(walletViews(ownerBToken), "MEMBER_FAMILY", ownerAUserId, "100.0000");

        assertThat(topUp(merchant, ownerAUserId, "25.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertBalance(walletViews(ownerBToken), "MEMBER_FAMILY", ownerAUserId, "125.0000");

        ResponseEntity<Map<String, Object>> ownerBInvitation =
                addMember(ownerBToken, ownerAMobile, "Family Owner A");
        assertThat(ownerBInvitation.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + firstInvitationId(ownerBInvitation) + "/accept", null, ownerAToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        long ownerBFamilyMemberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = (SELECT id FROM app.customer_families WHERE owner_user_id = ?) "
                + "AND user_id = ?", ownerBUserId, ownerAUserId);
        assertThat(send("PUT", "/api/v1/customers/families/"
                        + queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerBUserId)
                        + "/members/" + ownerBFamilyMemberId + "/wallet-permissions",
                Map.of("walletAccountIds", List.of(walletAccountId(ownerBUserId, merchant.merchantId()))),
                ownerBToken).getStatusCode()).isEqualTo(HttpStatus.OK);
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
        long invitationId = firstInvitationId(added);
        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, memberUserId)).isZero();
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + invitationId + "/accept", null, memberToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        long membershipId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, memberUserId);

        assertThat(send("DELETE", "/api/v1/customers/families/me/members/" + membershipId,
                null, ownerToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE id = ? AND status = 'INACTIVE'", membershipId)).isEqualTo(1);
        assertThat(queryLong("SELECT count(*) FROM app.customer_families "
                + "WHERE id = ? AND owner_user_id = ?", familyId, ownerUserId)).isEqualTo(1);

        ResponseEntity<Map<String, Object>> readded = addMember(ownerToken, memberMobile, "Membership Member");
        assertThat(readded.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(firstDataItem(readded).get("familyMemberId")).isNull();
        assertThat(firstDataItem(readded).get("status")).isEqualTo("PENDING");
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE id = ? AND status = 'INACTIVE'", membershipId)).isEqualTo(1);
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + firstInvitationId(readded) + "/accept", null, memberToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, memberUserId)).isEqualTo(membershipId);
        assertThat(queryLong("SELECT count(*) FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ? AND status = 'ACTIVE'",
                familyId, memberUserId)).isEqualTo(1);
        assertThat(get("/api/v1/customers/families/me", ownerToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(get("/api/v1/customers/families/me", memberToken).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void ownerCanGrantReplaceAndRevokeSelectedFamilyWallets() throws SQLException {
        String ownerMobile = randomMobile();
        String memberMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Wallet Sharing Owner");
        String memberToken = signUpCustomer(memberMobile, "Wallet Sharing Member");
        long ownerUserId = customerUserId(ownerMobile);
        long memberUserId = customerUserId(memberMobile);
        ApprovedMerchant firstMerchant = approvedMerchant("Shared Wallet One");
        ApprovedMerchant secondMerchant = approvedMerchant("Shared Wallet Two");
        ApprovedMerchant memberMerchant = approvedMerchant("Member Individual Wallet");

        assertThat(topUp(firstMerchant, ownerUserId, "100.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(secondMerchant, ownerUserId, "200.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(memberMerchant, memberUserId, "50.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<Map<String, Object>> invitation =
                addMember(ownerToken, memberMobile, "Wallet Sharing Member");
        assertThat(invitation.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + firstInvitationId(invitation) + "/accept", null, memberToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);
        long memberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, memberUserId);
        long firstWalletId = walletAccountId(ownerUserId, firstMerchant.merchantId());
        long secondWalletId = walletAccountId(ownerUserId, secondMerchant.merchantId());
        long memberWalletId = walletAccountId(memberUserId, memberMerchant.merchantId());
        String permissionsUrl = "/api/v1/customers/families/" + familyId
                + "/members/" + memberId + "/wallet-permissions";

        ResponseEntity<Map<String, Object>> optionsResponse = get(
                "/api/v1/customers/families/" + familyId + "/wallet-options", ownerToken);
        assertThat(optionsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> walletOptions = (List<Map<String, Object>>) data(optionsResponse);
        assertThat(walletOptions).extracting(option -> ((Number) option.get("walletAccountId")).longValue())
                .containsExactlyInAnyOrder(firstWalletId, secondWalletId);

        assertFamilyWalletCount(walletViews(memberToken), 0);
        assertThat(send("PUT", permissionsUrl, Map.of("walletAccountIds", List.of(firstWalletId)),
                ownerToken).getStatusCode()).isEqualTo(HttpStatus.OK);
        ResponseEntity<Map<String, Object>> permissionsResponse = get(permissionsUrl, ownerToken);
        assertThat(permissionsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(data(permissionsResponse)).isEqualTo(List.of(firstWalletId));
        assertThat(walletViews(memberToken)).anySatisfy(view -> {
            assertThat(view.get("walletView")).isEqualTo("MEMBER_FAMILY");
            assertThat(((Number) view.get("walletAccountId")).longValue()).isEqualTo(firstWalletId);
        });
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> joinedFamilies = (List<Map<String, Object>>) data(
                get("/api/v1/customers/families/me/joined", memberToken)).get("families");
        assertThat(joinedFamilies).singleElement().satisfies(family ->
                assertThat(family.get("merchantNames")).isEqualTo(List.of("Shared Wallet One")));
        assertThat(walletViews(memberToken)).noneMatch(view ->
                "MEMBER_FAMILY".equals(view.get("walletView"))
                        && ((Number) view.get("walletAccountId")).longValue() == secondWalletId);
        assertThat(send("PUT", permissionsUrl, Map.of("walletAccountIds", List.of(memberWalletId)),
                ownerToken).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        assertThat(send("PUT", permissionsUrl,
                Map.of("walletAccountIds", List.of(firstWalletId, secondWalletId)), ownerToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(walletViews(memberToken)).filteredOn(view ->
                "MEMBER_FAMILY".equals(view.get("walletView"))).hasSize(2);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> joinedFamiliesWithTwoGrants = (List<Map<String, Object>>) data(
                get("/api/v1/customers/families/me/joined", memberToken)).get("families");
        assertThat(joinedFamiliesWithTwoGrants).singleElement().satisfies(family ->
                assertThat(family.get("merchantNames"))
                        .isEqualTo(List.of("Shared Wallet One", "Shared Wallet Two")));
        assertThat(send("PUT", permissionsUrl, Map.of("walletAccountIds", List.of()), ownerToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);
        assertFamilyWalletCount(walletViews(memberToken), 0);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> joinedFamiliesAfterRevoke = (List<Map<String, Object>>) data(
                get("/api/v1/customers/families/me/joined", memberToken)).get("families");
        assertThat(joinedFamiliesAfterRevoke).singleElement().satisfies(family ->
                assertThat(family.get("merchantNames")).isEqualTo(List.of()));

        assertThat(walletViews(memberToken)).anySatisfy(view -> {
            assertThat(view.get("walletView")).isEqualTo("INDIVIDUAL");
            assertThat(((Number) view.get("walletOwnerUserId")).longValue()).isEqualTo(memberUserId);
            assertThat(new BigDecimal(view.get("balance").toString())).isEqualByComparingTo("50.0000");
        });
        assertThat(balance(ownerUserId, firstMerchant.merchantId())).isEqualByComparingTo("100.0000");
        assertThat(balance(ownerUserId, secondMerchant.merchantId())).isEqualByComparingTo("200.0000");
    }

    @Test
    void merchantsAccountsIncludesOnlyGrantedFamilyWalletsAndPrefersOwnDuplicate() throws SQLException {
        String ownerMobile = randomMobile();
        String memberMobile = randomMobile();
        String ownerToken = signUpCustomer(ownerMobile, "Rushi");
        String memberToken = signUpCustomer(memberMobile, "Abhi");
        long ownerUserId = customerUserId(ownerMobile);
        long memberUserId = customerUserId(memberMobile);

        ApprovedMerchant royalSalon = approvedMerchant("Royal Salon");
        ApprovedMerchant carWash = approvedMerchant("Car Wash");
        ApprovedMerchant habibSalon = approvedMerchant("Habib Salon");
        assertThat(topUp(royalSalon, ownerUserId, "100.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(carWash, ownerUserId, "200.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(habibSalon, ownerUserId, "300.0000").getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(topUp(royalSalon, memberUserId, "50.0000").getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> invitation = addMember(ownerToken, memberMobile, "Abhi");
        assertThat(invitation.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(send("POST", "/api/v1/customers/families/me/invitations/"
                + firstInvitationId(invitation) + "/accept", null, memberToken).getStatusCode())
                .isEqualTo(HttpStatus.OK);

        long familyId = queryLong("SELECT id FROM app.customer_families WHERE owner_user_id = ?", ownerUserId);
        long memberId = queryLong("SELECT id FROM app.customer_family_members "
                + "WHERE customer_family_id = ? AND user_id = ?", familyId, memberUserId);
        long ownerCarWashWalletId = walletAccountId(ownerUserId, carWash.merchantId());
        long memberRoyalWalletId = walletAccountId(memberUserId, royalSalon.merchantId());
        assertThat(send("PUT", "/api/v1/customers/families/" + familyId
                        + "/members/" + memberId + "/wallet-permissions",
                Map.of("walletAccountIds", List.of(
                        walletAccountId(ownerUserId, royalSalon.merchantId()), ownerCarWashWalletId)), ownerToken)
                .getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<Map<String, Object>> response = get(
                "/api/v1/customers/merchants-accounts?cust_id=" + memberUserId, memberToken);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> merchants = (List<Map<String, Object>>) data(response);
        assertThat(merchants).hasSize(2);
        Map<String, Object> royal = merchants.stream()
                .filter(merchant -> "Royal Salon".equals(merchant.get("businessName")))
                .findFirst().orElseThrow();
        assertThat(((Number) royal.get("merchantId")).longValue()).isEqualTo(royalSalon.merchantId());
        assertThat(((Number) royal.get("walletAccountId")).longValue()).isEqualTo(memberRoyalWalletId);
        assertThat(royal).containsEntry("accountType", "PREPAID");
        assertThat(new BigDecimal(royal.get("balance").toString())).isEqualByComparingTo("50.0000");

        Map<String, Object> carWashWallet = merchants.stream()
                .filter(merchant -> "Car Wash".equals(merchant.get("businessName")))
                .findFirst().orElseThrow();
        assertThat(((Number) carWashWallet.get("merchantId")).longValue()).isEqualTo(carWash.merchantId());
        assertThat(((Number) carWashWallet.get("walletAccountId")).longValue()).isEqualTo(ownerCarWashWalletId);
        assertThat(new BigDecimal(carWashWallet.get("balance").toString())).isEqualByComparingTo("200.0000");
        assertThat(merchants).noneMatch(merchant -> "Habib Salon".equals(merchant.get("businessName")));
        assertThat(merchants).extracting(merchant -> merchant.get("merchantId"))
                .doesNotHaveDuplicates();
    }

    private ResponseEntity<Map<String, Object>> addMember(String ownerToken, String memberMobile, String name) {
        return addMember(ownerToken, memberMobile, name, null);
    }

    private ResponseEntity<Map<String, Object>> addMember(
            String ownerToken, String memberMobile, String name, List<Long> walletAccountIds) {
        Map<String, Object> member = new java.util.HashMap<>(Map.of(
                        "name", name,
                        "mobNo", memberMobile,
                        "relation", "family"));
        if (walletAccountIds != null) {
            member.put("walletAccountIds", walletAccountIds);
        }
        return send("POST", "/api/v1/customers/families/me/members",
                Map.of("members", List.of(member)), ownerToken);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> firstDataItem(ResponseEntity<Map<String, Object>> response) {
        return ((List<Map<String, Object>>) data(response)).get(0);
    }

    private static long firstInvitationId(ResponseEntity<Map<String, Object>> response) {
        return ((Number) firstDataItem(response).get("invitationId")).longValue();
    }

    private List<Map<String, Object>> walletViews(String token) {
        ResponseEntity<Map<String, Object>> response = get("/api/v1/customers/wallet-visibility", token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> views = (List<Map<String, Object>>) data(response);
        return views;
    }

    private static void assertFamilyWalletCount(List<Map<String, Object>> views, int expectedCount) {
        assertThat(views).filteredOn(view -> "MEMBER_FAMILY".equals(view.get("walletView")))
                .hasSize(expectedCount);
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

    private static long walletAccountId(long customerUserId, long merchantId) throws SQLException {
        return queryLong("SELECT id FROM app.customer_wallet_accounts WHERE customer_id = ? AND merchant_id = ?",
                customerUserId, merchantId);
    }

    private record ApprovedMerchant(long merchantId, String ownerToken) {}
}
