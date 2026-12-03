package com.merchantplatform.merchant.controller;

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.merchantplatform.common.constants.ApiPaths;
import com.merchantplatform.common.response.ApiResponse;
import com.merchantplatform.merchant.dto.MerchantMembershipResponse;
import com.merchantplatform.merchant.service.StaffService;
import com.merchantplatform.security.SecurityUtils;

/**
 * The signed-in user's own merchant memberships and pending staff invitations.
 */
@Tag(name = "My merchant memberships")
@RestController
@RequestMapping(ApiPaths.API_V1 + "/me/staff-memberships")
public class MyStaffMembershipController {

    private final StaffService staffService;

    public MyStaffMembershipController(StaffService staffService) {
        this.staffService = staffService;
    }

    @Operation(summary = "My ACTIVE and PENDING memberships (owner and staff)")
    @GetMapping
    public ResponseEntity<ApiResponse<List<MerchantMembershipResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success(staffService.myMemberships(SecurityUtils.currentUserId())));
    }

    @Operation(summary = "Accept a pending staff invitation")
    @PostMapping("/{membershipId}/accept")
    public ResponseEntity<ApiResponse<MerchantMembershipResponse>> accept(@PathVariable Long membershipId) {
        return ResponseEntity.ok(ApiResponse.success("Invitation accepted",
                staffService.respondToInvitation(SecurityUtils.currentUserId(), membershipId, true)));
    }

    @Operation(summary = "Decline a pending staff invitation")
    @PostMapping("/{membershipId}/decline")
    public ResponseEntity<ApiResponse<MerchantMembershipResponse>> decline(@PathVariable Long membershipId) {
        return ResponseEntity.ok(ApiResponse.success("Invitation declined",
                staffService.respondToInvitation(SecurityUtils.currentUserId(), membershipId, false)));
    }
}
