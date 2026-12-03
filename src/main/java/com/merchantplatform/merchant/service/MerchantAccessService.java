package com.merchantplatform.merchant.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.common.exception.UnauthorizedAccessException;
import com.merchantplatform.identity.repository.IdentityRolePermissionRepository;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.entity.MerchantStaff;
import com.merchantplatform.merchant.enums.StaffStatus;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.merchant.repository.MerchantStaffRepository;
import com.merchantplatform.security.SecurityUtils;

/**
 * Server-side merchant authorization. A merchant id in a URL only selects the merchant; it is never trusted.
 * The caller must hold an ACTIVE {@code merchant_staff} row there, and that row's role must grant the
 * required permission. Non-members get 404 so the response never confirms that a merchant exists.
 */
@Service
public class MerchantAccessService {

    public static final String MERCHANT_NOT_FOUND = "Merchant not found";

    private final MerchantRepository merchantRepository;
    private final MerchantStaffRepository staffRepository;
    private final IdentityRolePermissionRepository rolePermissionRepository;

    public MerchantAccessService(MerchantRepository merchantRepository, MerchantStaffRepository staffRepository,
                                 IdentityRolePermissionRepository rolePermissionRepository) {
        this.merchantRepository = merchantRepository;
        this.staffRepository = staffRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    /** Any ACTIVE member (owner, manager or cashier) of the merchant. */
    @Transactional(readOnly = true)
    public MerchantAccess requireMember(Long merchantId) {
        Long userId = SecurityUtils.currentUserId();
        MerchantStaff membership = staffRepository.findByMerchantIdAndUserIdAndStatus(merchantId, userId, StaffStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException(MERCHANT_NOT_FOUND));
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException(MERCHANT_NOT_FOUND));
        List<String> permissions = rolePermissionRepository.findActivePermissionCodesOfRole(membership.getRole());
        return new MerchantAccess(merchant, membership, permissions);
    }

    /** An ACTIVE member whose merchant role grants {@code permission}. */
    @Transactional(readOnly = true)
    public MerchantAccess requirePermission(Long merchantId, String permission) {
        MerchantAccess access = requireMember(merchantId);
        if (!access.permissions().contains(permission)) {
            throw new UnauthorizedAccessException("You do not have permission to perform this action");
        }
        return access;
    }

    /** As {@link #requirePermission}, and the merchant must be approved (ACTIVE). */
    @Transactional(readOnly = true)
    public MerchantAccess requirePermissionOnActiveMerchant(Long merchantId, String permission) {
        MerchantAccess access = requirePermission(merchantId, permission);
        if (!access.merchant().isActive()) {
            throw new BusinessValidationException("This action is available after the merchant is approved");
        }
        return access;
    }

    /**
     * @param permissions permission codes granted by the caller's role at this merchant
     */
    public record MerchantAccess(Merchant merchant, MerchantStaff membership, List<String> permissions) {
    }
}
