package com.merchantplatform.merchant.service;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.merchantplatform.customer.dto.CustomerSearchResponse;
import com.merchantplatform.merchant.dto.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.audit.AuditAction;
import com.merchantplatform.audit.service.AuditService;
import com.merchantplatform.audit.service.AuditService.AuditEntry;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.common.util.LogMasking;
import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.service.AuthService;
import com.merchantplatform.identity.service.MobileNumberNormalizer;
import com.merchantplatform.identity.service.ProfilePhotoUrlBuilder;
import com.merchantplatform.identity.service.RoleAssignmentService;
import com.merchantplatform.merchant.entity.MerchantStaff;
import com.merchantplatform.merchant.enums.StaffStatus;
import com.merchantplatform.merchant.repository.MerchantStaffRepository;
import com.merchantplatform.merchant.service.MerchantAccessService.MerchantAccess;
import com.merchantplatform.security.SecurityUtils;

/**
 * Staff registration and management.
 * <ol>
 *   <li>The owner creates a staff login with a PIN and role MANAGER or CASHIER (merchant must be ACTIVE).</li>
 *   <li>A new login and its merchant membership are created ACTIVE in the same transaction.</li>
 *   <li>An existing account is invited without changing its credentials and must accept the membership.</li>
 * </ol>
 * Memberships are never deleted, so collections stay attributable to the staff member who handled them.
 */
@Slf4j
@Service
public class StaffService {

    static final String STAFF_MANAGE = "STAFF_MANAGE";
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<StaffStatus> ALL_STATUSES = EnumSet.allOf(StaffStatus.class);

    private final MerchantAccessService accessService;
    private final MerchantStaffRepository staffRepository;
    private final MerchantMembershipService membershipService;
    private final IdentityUserRepository userRepository;
    private final RoleAssignmentService roleAssignmentService;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final ProfilePhotoUrlBuilder profilePhotoUrlBuilder;

    public StaffService(MerchantAccessService accessService, MerchantStaffRepository staffRepository,
                        MerchantMembershipService membershipService, IdentityUserRepository userRepository,
                        RoleAssignmentService roleAssignmentService, MobileNumberNormalizer mobileNumberNormalizer,
                        PasswordEncoder passwordEncoder, AuditService auditService,
                        ProfilePhotoUrlBuilder profilePhotoUrlBuilder) {
        this.accessService = accessService;
        this.staffRepository = staffRepository;
        this.membershipService = membershipService;
        this.userRepository = userRepository;
        this.roleAssignmentService = roleAssignmentService;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.profilePhotoUrlBuilder = profilePhotoUrlBuilder;
    }

    // ---- owner side ----------------------------------------------------------------------------------------

    @Transactional
    public StaffResponse addStaff(Long merchantId, StaffCreateRequest request) {
        MerchantAccess access = accessService.requirePermissionOnActiveMerchant(merchantId, STAFF_MANAGE);
        String mobile = mobileNumberNormalizer.normalize(request.mobileNumber());
        Optional<IdentityUser> existingUser = userRepository.findByMobileNumber(mobile);

        IdentityUser user;
        MerchantStaff staff;
        String role = request.role();
        if (existingUser.isPresent()) {
            user = existingUser.get();
            if (user.getId().equals(access.membership().getUserId())) {
                throw new BusinessValidationException("You cannot add yourself as staff");
            }
            if (user.getStatus() == UserStatus.INACTIVE || user.getStatus() == UserStatus.SUSPENDED) {
                throw new BusinessValidationException("This account cannot be added as staff");
            }
            if (user.getStatus() != UserStatus.ACTIVE) {
                throw new BusinessValidationException("This account is not active and cannot accept a staff invitation");
            }
            staff = reinviteOrCreate(merchantId, user.getId(), role);
        } else {
            String email = AuthService.normalizeEmail(request.email());
            if (email != null && userRepository.existsByEmail(email)) {
                throw new DuplicateResourceException("Email is already registered");
            }
            user = userRepository.saveAndFlush(IdentityUser.create(mobile, request.firstName().strip(),
                    AuthService.blankToNull(request.lastName()), email, passwordEncoder.encode(request.pin()),
                    UserType.STAFF, UserStatus.ACTIVE));
            staff = staffRepository.save(MerchantStaff.of(merchantId, user.getId(), role, StaffStatus.ACTIVE));
        }
        staffRepository.flush();
        roleAssignmentService.grant(user.getId(), RoleCodes.MERCHANT_USER);
        auditService.record(new AuditEntry(SecurityUtils.currentUserId(), merchantId, AuditAction.STAFF_ADDED,
                AuditAction.ENTITY_MERCHANT_STAFF, staff.getId(), null, "{\"role\":\"" + role + "\"}"));
        log.info("Staff {} ({}) added to merchant {} as {}", staff.getId(), LogMasking.maskMobile(mobile), merchantId,
                role);
        return view(merchantId, staff.getId());
    }

    @Transactional(readOnly = true)
    public StaffListResponse listStaff(Long merchantId, StaffStatus status, int page, int size) {
//        accessService.requirePermission(merchantId, STAFF_MANAGE);
        Set<StaffStatus> statuses = status == null ? ALL_STATUSES : EnumSet.of(status);
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        return StaffListResponse.from(staffRepository.findStaff(merchantId, statuses, pageRequest)
                .map(staff -> StaffResponse.from(staff,
                        profilePhotoUrlBuilder.toUrl(staff.userId(), staff.profileImagePath()))));
    }

    @Transactional(readOnly = true)
    public StaffDetailsResponse getStaff(Long merchantId, Long staffId) {
        accessService.requirePermission(merchantId, STAFF_MANAGE);
        return staffRepository.findStaffView(merchantId, staffId)
                .map(staff -> StaffDetailsResponse.from(staff,
                        profilePhotoUrlBuilder.toUrl(staff.userId(), staff.profileImagePath())))
                .orElseGet(StaffDetailsResponse::notPresent);
    }

    @Transactional
    public StaffResponse updateStaff(Long merchantId, Long staffId, StaffUpdateRequest request) {
       // MerchantAccess access = accessService.requirePermission(merchantId, STAFF_MANAGE);
        MerchantStaff staff = staffRepository.findByIdAndMerchantId(staffId, merchantId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));
        if (staff.isOwner()) {
            throw new BusinessValidationException("The owner's membership cannot be changed");
        }
//        if (staff.getUserId().equals(access.membership().getUserId())) {
//            throw new BusinessValidationException("You cannot change your own membership");
//        }
//        if (request.role() != null) {
//            staff.setRole(request.role());
//        }
        if (request.status() != null) {
            staff.setStatus(StaffStatus.valueOf(request.status()));
        }
        auditService.record(new AuditEntry(SecurityUtils.currentUserId(), merchantId, AuditAction.STAFF_UPDATED,
                AuditAction.ENTITY_MERCHANT_STAFF, staff.getId(), null,
                "{\"role\":\"" + staff.getRole() + "\",\"status\":\"" + staff.getStatus() + "\"}"));
        log.info("Staff {} of merchant {} updated: role {}, status {}", staff.getId(), merchantId, staff.getRole(),
                staff.getStatus());
        staffRepository.flush();
        return view(merchantId, staff.getId());
    }

    // ---- staff side ----------------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<MerchantMembershipResponse> myMemberships(Long userId) {
        return membershipService.visibleMemberships(userId).stream().map(MerchantMembershipResponse::from).toList();
    }

    @Transactional
    public MerchantMembershipResponse respondToInvitation(Long userId, Long membershipId, boolean accept) {
        MerchantStaff staff = staffRepository.findByIdAndUserId(membershipId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation not found"));
        if (staff.getStatus() != StaffStatus.PENDING) {
            throw new BusinessValidationException("This invitation is no longer pending");
        }
        staff.setStatus(accept ? StaffStatus.ACTIVE : StaffStatus.DECLINED);
        staffRepository.flush();
        auditService.record(new AuditEntry(userId, staff.getMerchantId(),
                accept ? AuditAction.STAFF_INVITATION_ACCEPTED : AuditAction.STAFF_INVITATION_DECLINED,
                AuditAction.ENTITY_MERCHANT_STAFF, staff.getId(), null, null));
        return membershipService.visibleMemberships(userId).stream()
                .filter(view -> view.membershipId().equals(membershipId))
                .findFirst()
                .map(MerchantMembershipResponse::from)
                .orElseGet(() -> new MerchantMembershipResponse(staff.getId(), staff.getMerchantId(), null, null, null,
                        staff.getRole(), staff.getStatus().name()));
    }

    // ---- helpers --------------------------------------------------------------------------------------------

    private MerchantStaff reinviteOrCreate(Long merchantId, Long userId, String role) {
        Optional<MerchantStaff> existing = staffRepository.findByMerchantIdAndUserId(merchantId, userId);
        if (existing.isEmpty()) {
            return staffRepository.save(MerchantStaff.of(merchantId, userId, role, StaffStatus.PENDING));
        }
        MerchantStaff staff = existing.get();
        if (staff.isOwner() || staff.getStatus() == StaffStatus.ACTIVE || staff.getStatus() == StaffStatus.PENDING) {
            throw new DuplicateResourceException("This person is already a member of this merchant");
        }
        staff.setRole(role);
        staff.setStatus(StaffStatus.PENDING);
        return staff;
    }

    private StaffResponse view(Long merchantId, Long staffId) {
        return staffRepository.findStaffView(merchantId, staffId)
                .map(staff -> StaffResponse.from(staff,
                        profilePhotoUrlBuilder.toUrl(staff.userId(), staff.profileImagePath())))
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));
    }

    @Transactional(readOnly = true)
    public Page<StaffSearchResponse> searchStaff(String search, Long merchantId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

          return staffRepository.searchStaff(search, merchantId, pageable)
                .map(row -> new StaffSearchResponse(
                        row.getMobileNumber(),
                        row.getName(),
                        row.getDob(),
                        row.getGender(),
                        row.getMerchantId(),
                        row.getStatus(),
                        row.getRole()));
    }
}
