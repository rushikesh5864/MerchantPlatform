package com.merchantplatform.customer.controller;

import com.merchantplatform.customer.dto.*;
import com.merchantplatform.customer.service.CustomerMerchantService;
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
import java.util.List;

@Tag(name = "Customer Management")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/customers")
public class CustomerController {

    private final CustomerFamilyService familyService;
    private final CustomerMerchantService customerMerchantService;
    private final CustomerService customerService;

    public CustomerController(CustomerFamilyService familyService,CustomerMerchantService customerMerchantService,CustomerService customerService) {
        this.familyService = familyService;
        this.customerMerchantService = customerMerchantService;
        this.customerService = customerService;
    }

    // CHANGED: family ID is explicit; request can contain multiple members.
    @Operation(summary = "Add one or more family members")
    @PostMapping("/families/{customerFamilyId}/members")
    public ResponseEntity<ApiResponse<List<FamilyMemberResponse>>> addFamilyMembers(
            @PathVariable Long customerFamilyId,
            @Valid @RequestBody AddFamilyMembersRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Family members added",
                        familyService.addMembers(customerFamilyId, request.members())));
    }

    // CHANGED: family ID scopes the member update to the correct family.
    @Operation(summary = "Update a family member")
    @PutMapping("/families/{customerFamilyId}/members/{familyMemberId}")
    public ResponseEntity<ApiResponse<FamilyMemberResponse>> updateFamilyMember(
            @PathVariable Long customerFamilyId,
            @PathVariable Long familyMemberId,
            @Valid @RequestBody FamilyMemberRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Family member updated",
                familyService.update(customerFamilyId, familyMemberId, request)));
    }

    @Operation(summary = "List wallet accounts that the family owner can share")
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

    @Operation(summary = "Search all customers by name or phone number")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<CustomerSearchResponse>>> searchCustomers(
            @RequestParam String search, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(customerService.searchCustomers(search, page, size)));
    }

}