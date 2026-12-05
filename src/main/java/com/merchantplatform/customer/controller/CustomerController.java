package com.merchantplatform.customer.controller;

import com.merchantplatform.customer.dto.AddFamilyMembersRequest;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.customer.dto.FamilyMemberRequest;
import com.merchantplatform.customer.dto.FamilyMemberResponse;
import com.merchantplatform.customer.service.CustomerFamilyService;

import java.util.List;

//@Tag(name = "Customer Management")
//@RestController
//@RequestMapping(ApiPaths.API_V1 + "/customers")
//public class CustomerController {
//
//    private final CustomerFamilyService familyService;
//
//    public CustomerController(CustomerFamilyService familyService) {
//        this.familyService = familyService;
//    }
//
//    @Operation(summary = "Add a family member")
//    @PostMapping("/family-members")
//    public ResponseEntity<ApiResponse<FamilyMemberResponse>> addFamilyMember(
//            @Valid @RequestBody FamilyMemberRequest request) {
//        return ResponseEntity.status(HttpStatus.CREATED).body(
//                ApiResponse.success("Family member added", familyService.add(request)));
//    }
//
//    @Operation(summary = "Update a family member")
//    @PutMapping("/family-members/{familyMemberId}")
//    public ResponseEntity<ApiResponse<FamilyMemberResponse>> updateFamilyMember(
//            @PathVariable Long familyMemberId,
//            @Valid @RequestBody FamilyMemberRequest request) {
//        return ResponseEntity.ok(ApiResponse.success(
//                "Family member updated", familyService.update(familyMemberId, request)));
//    }
//}

@Tag(name = "Customer Management")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/customers")
public class CustomerController {

    private final CustomerFamilyService familyService;

    public CustomerController(CustomerFamilyService familyService) {
        this.familyService = familyService;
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
}