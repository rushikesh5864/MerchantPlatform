package com.merchantplatform.customer.controller;

import com.merchantplatform.customer.dto.*;
import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.service.CustomerMerchantService;
import com.merchantplatform.merchant.dto.MerchantOfferResponse;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.customer.service.CustomerFamilyService;
import com.merchantplatform.customer.service.CustomerService;
import com.merchantplatform.wallet.dto.CustomerWalletVisibilityResponse;
import com.merchantplatform.wallet.dto.CustomerMerchantWalletResponse;
import com.merchantplatform.wallet.dto.MyWalletsResponse;
import com.merchantplatform.wallet.service.CustomerWalletVisibilityService;
import java.util.List;

@Tag(name = "Customer Management")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/customers")
public class CustomerController {

    private final CustomerFamilyService familyService;
    private final CustomerMerchantService customerMerchantService;
    private final CustomerService customerService;
    private final CustomerWalletVisibilityService walletVisibilityService;

    public CustomerController(
            CustomerFamilyService familyService,
            CustomerMerchantService customerMerchantService,
            CustomerService customerService,
            CustomerWalletVisibilityService walletVisibilityService) {
        this.familyService = familyService;
        this.customerMerchantService = customerMerchantService;
        this.customerService = customerService;
        this.walletVisibilityService = walletVisibilityService;
    }

    @Operation(summary = "Get the authenticated customer's family")
    @GetMapping("/families/me")
    public ResponseEntity<ApiResponse<CustomerFamilyResponse>> getMyFamily() {
        return ResponseEntity.ok(ApiResponse.success(familyService.getMyFamily()));
    }

    @Operation(summary = "List members of the authenticated customer's family")
    @GetMapping("/families/me/members")
    public ResponseEntity<ApiResponse<List<FamilyMemberResponse>>> getMyFamilyMembers() {
        return ResponseEntity.ok(ApiResponse.success(familyService.getMyMembers()));
    }

    @Operation(summary = "List families the authenticated customer has actively joined")
    @GetMapping({"/families/me/joined", "/families/me/memberships"})
    public ResponseEntity<ApiResponse<CustomerJoinedFamiliesResponse>> getMyFamilyMemberships() {
        return ResponseEntity.ok(ApiResponse.success(familyService.getMyFamilyMemberships()));
    }

    @Operation(summary = "Add members to the authenticated customer's family")
    @PostMapping("/families/me/members")
    public ResponseEntity<ApiResponse<List<FamilyMemberResponse>>> addMembersToMyFamily(
            @Valid @RequestBody AddFamilyMembersRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Family members processed", familyService.addMyMembers(request.members())));
    }

    @Operation(summary = "List pending family invitations for the authenticated customer")
    @GetMapping("/families/me/invitations")
    public ResponseEntity<ApiResponse<List<FamilyInvitationResponse>>> getMyFamilyInvitations() {
        return ResponseEntity.ok(ApiResponse.success(familyService.getMyPendingInvitations()));
    }

    @Operation(summary = "Accept a pending family invitation")
    @PostMapping("/families/me/invitations/{invitationId}/accept")
    public ResponseEntity<ApiResponse<FamilyInvitationResponse>> acceptFamilyInvitation(
            @PathVariable Long invitationId) {
        return ResponseEntity.ok(ApiResponse.success("Family invitation accepted",
                familyService.respondToInvitation(invitationId, true)));
    }

    @Operation(summary = "Reject a pending family invitation")
    @PostMapping("/families/me/invitations/{invitationId}/reject")
    public ResponseEntity<ApiResponse<FamilyInvitationResponse>> rejectFamilyInvitation(
            @PathVariable Long invitationId) {
        return ResponseEntity.ok(ApiResponse.success("Family invitation rejected",
                familyService.respondToInvitation(invitationId, false)));
    }

    @Operation(summary = "Remove a member from the authenticated customer's family")
    @DeleteMapping("/families/me/members/{familyMemberId}")
    public ResponseEntity<ApiResponse<Void>> removeMemberFromMyFamily(
            @PathVariable Long familyMemberId) {
        familyService.removeMyMember(familyMemberId);
        return ResponseEntity.ok(ApiResponse.success("Family member removed", null));
    }

    @Operation(summary = "Add one or more family members")
    @PostMapping("/families/{customerFamilyId}/members")
    public ResponseEntity<ApiResponse<List<FamilyMemberResponse>>> addFamilyMembers(
            @PathVariable Long customerFamilyId,
            @Valid @RequestBody AddFamilyMembersRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Family members added",
                        familyService.addMembers(customerFamilyId, request.members())));
    }

    @Operation(summary = "Update a family member's relationship")
    @PutMapping("/families/{customerFamilyId}/members/{familyMemberId}")
    public ResponseEntity<ApiResponse<FamilyMemberResponse>> updateFamilyMember(
            @PathVariable Long customerFamilyId,
            @PathVariable Long familyMemberId,
            @Valid @RequestBody FamilyMemberRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Family member updated",
                familyService.update(customerFamilyId, familyMemberId, request)));
    }

    @Operation(summary = "List the family owner's wallet accounts available for sharing")
    @GetMapping("/families/{customerFamilyId}/wallet-options")
    public ResponseEntity<ApiResponse<List<FamilyWalletOptionResponse>>> getFamilyWalletOptions(
            @PathVariable Long customerFamilyId) {
        return ResponseEntity.ok(ApiResponse.success(
                familyService.getOwnerWalletOptions(customerFamilyId)));
    }

    @Operation(summary = "Get wallet accounts shared with a family member")
    @GetMapping("/families/{customerFamilyId}/members/{familyMemberId}/wallet-permissions")
    public ResponseEntity<ApiResponse<List<Long>>> getFamilyMemberWalletPermissions(
            @PathVariable Long customerFamilyId,
            @PathVariable Long familyMemberId) {
        return ResponseEntity.ok(ApiResponse.success(
                familyService.getWalletPermissions(customerFamilyId, familyMemberId)));
    }

    @Operation(summary = "Replace wallet accounts shared with a family member")
    @PutMapping("/families/{customerFamilyId}/members/{familyMemberId}/wallet-permissions")
    public ResponseEntity<ApiResponse<List<Long>>> replaceFamilyMemberWalletPermissions(
            @PathVariable Long customerFamilyId,
            @PathVariable Long familyMemberId,
            @Valid @RequestBody FamilyWalletPermissionRequest request) {
        familyService.updateWalletPermissions(
                customerFamilyId, familyMemberId, request.walletAccountIds());
        return ResponseEntity.ok(ApiResponse.success(
                "Family wallet permissions updated", request.walletAccountIds()));
    }

    @Operation(summary = "Get merchants and wallet accounts details for a customer")
    @GetMapping("/merchants-accounts")
    public ResponseEntity<ApiResponse<List<CustomerMerchantResponse>>> getMerchants(
            @RequestParam("cust_id") Long customerId) {
        return ResponseEntity.ok(ApiResponse.success(
                customerMerchantService.getMerchants(customerId)));
    }

    @Operation(summary = "Get merchants and wallet accounts details for a customerFamily")
    @GetMapping("/wallet-accounts")
    public ResponseEntity<ApiResponse<List<CustomerFamilyMerchantWalletDetails>>> getWalletAccountsDetails(
            @RequestParam("cust_family_id") Long customerFamilyId) {
        return ResponseEntity.ok(ApiResponse.success(
                customerMerchantService.getWalletAccountsDetails(customerFamilyId)));
    }

    @Operation(summary = "View individual and family wallet balances")
    @GetMapping("/wallet-visibility")
    public ResponseEntity<ApiResponse<List<CustomerWalletVisibilityResponse>>> getWalletVisibility() {
        return ResponseEntity.ok(ApiResponse.success(
                walletVisibilityService.getWalletsForCurrentCustomer()));
    }

    @Operation(summary = "Get the authenticated customer's individual and authorized family wallets")
    @GetMapping("/me/wallets")
    public ResponseEntity<ApiResponse<MyWalletsResponse>> getMyWallets() {
        return ResponseEntity.ok(ApiResponse.success(walletVisibilityService.getMyWallets()));
    }

    @Operation(summary = "Get the authenticated customer's and authorized family wallets for a merchant")
    @GetMapping("/me/wallets/merchants/{merchantId}")
    public ResponseEntity<ApiResponse<List<CustomerMerchantWalletResponse>>> getMyMerchantWallets(
            @PathVariable Long merchantId) {
        return ResponseEntity.ok(ApiResponse.success(
                walletVisibilityService.getWalletsForCurrentCustomerAndMerchant(merchantId)));
    }

    @Operation(summary = "Search all customers by name or phone number")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<CustomerSearchResponse>>> searchCustomers(
            @RequestParam String search, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(customerService.searchCustomers(search, page, size)));
    }

    @Operation(summary = "Delete customer by userId")
    @PatchMapping("/delete-customer")
    public ResponseEntity<ApiResponse<Customer>> inactiveCustomer(
            @RequestParam Long userId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Customer deleted successfully",
                        customerService.inactiveCustomer(userId)));
    }

}