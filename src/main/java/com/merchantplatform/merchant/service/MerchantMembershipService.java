package com.merchantplatform.merchant.service;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.merchant.dto.MerchantMembershipView;
import com.merchantplatform.merchant.enums.StaffStatus;
import com.merchantplatform.merchant.repository.MerchantStaffRepository;

/**
 * Read-only view of which merchants a user belongs to, used by login and the profile.
 */
@Service
public class MerchantMembershipService {

    static final Set<String> STAFF_ROLES = Set.of(RoleCodes.MERCHANT_MANAGER, RoleCodes.MERCHANT_CASHIER);
    private static final Set<StaffStatus> VISIBLE = EnumSet.of(StaffStatus.ACTIVE, StaffStatus.PENDING);

    private final MerchantStaffRepository staffRepository;

    public MerchantMembershipService(MerchantStaffRepository staffRepository) {
        this.staffRepository = staffRepository;
    }

    /** ACTIVE and PENDING memberships (owner and staff), ordered by business name. */
    @Transactional(readOnly = true)
    public List<MerchantMembershipView> visibleMemberships(Long userId) {
        return staffRepository.findMemberships(userId, VISIBLE);
    }

    /** True if the user owns at least one merchant (any merchant status). */
    @Transactional(readOnly = true)
    public boolean isActiveOwner(Long userId) {
        return staffRepository.existsByUserIdAndStatusAndRoleIn(userId, StaffStatus.ACTIVE, Set.of(RoleCodes.MERCHANT_OWNER));
    }

    /** True if the user is ACTIVE staff (manager or cashier) at at least one merchant. */
    @Transactional(readOnly = true)
    public boolean isActiveStaff(Long userId) {
        return staffRepository.existsByUserIdAndStatusAndRoleIn(userId, StaffStatus.ACTIVE, STAFF_ROLES);
    }
}
