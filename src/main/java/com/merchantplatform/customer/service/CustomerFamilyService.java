package com.merchantplatform.customer.service;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.dto.FamilyMemberRequest;
import com.merchantplatform.customer.dto.FamilyMemberResponse;
import com.merchantplatform.customer.dto.CustomerFamilyResponse;
import com.merchantplatform.customer.dto.CustomerFamilyMembershipResponse;
import com.merchantplatform.customer.dto.CustomerJoinedFamiliesResponse;
import com.merchantplatform.customer.dto.FamilyInvitationResponse;
import com.merchantplatform.customer.dto.FamilyWalletOptionResponse;
import com.merchantplatform.customer.entity.CustomerFamily;
import com.merchantplatform.customer.entity.CustomerFamilyInvitation;
import com.merchantplatform.customer.entity.CustomerFamilyMember;
import com.merchantplatform.customer.entity.CustomerFamilyMemberWalletPermission;
import com.merchantplatform.customer.repository.CustomerFamilyInvitationRepository;
import com.merchantplatform.customer.repository.CustomerFamilyMemberRepository;
import com.merchantplatform.customer.repository.CustomerFamilyMemberWalletPermissionRepository;
import com.merchantplatform.customer.repository.CustomerFamilyRepository;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.service.MobileNumberNormalizer;
import com.merchantplatform.notification.sms.FamilyInvitationSmsSender;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.entity.CustomerWalletAccount;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;
import com.merchantplatform.wallet.repository.FamilyWalletOptionProjection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CustomerFamilyService {

    private static final Duration INVITATION_LIFETIME = Duration.ofDays(30);

    private final CustomerFamilyRepository familyRepository;
    private final CustomerFamilyInvitationRepository invitationRepository;
    private final CustomerFamilyMemberRepository memberRepository;
    private final CustomerFamilyMemberWalletPermissionRepository permissionRepository;
    private final CustomerWalletAccountRepository walletRepository;
    private final CustomerRepository customerRepository;
    private final IdentityUserRepository userRepository;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final FamilyInvitationSmsSender invitationSmsSender;

    public CustomerFamilyService(
            CustomerFamilyRepository familyRepository,
            CustomerFamilyInvitationRepository invitationRepository,
            CustomerFamilyMemberRepository memberRepository,
            CustomerFamilyMemberWalletPermissionRepository permissionRepository,
            CustomerWalletAccountRepository walletRepository,
            CustomerRepository customerRepository,
            IdentityUserRepository userRepository,
            MobileNumberNormalizer mobileNumberNormalizer,
            FamilyInvitationSmsSender invitationSmsSender) {
        this.familyRepository = familyRepository;
        this.invitationRepository = invitationRepository;
        this.memberRepository = memberRepository;
        this.permissionRepository = permissionRepository;
        this.walletRepository = walletRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.invitationSmsSender = invitationSmsSender;
    }

    @Transactional(readOnly = true)
    public CustomerFamilyResponse getMyFamily() {
        CustomerFamily family = requireCurrentUsersFamily();
        return new CustomerFamilyResponse(
                family.getId(), family.getName(), family.getOwnerUserId(), family.getStatus());
    }

    @Transactional(readOnly = true)
    public List<FamilyMemberResponse> getMyMembers() {
        CustomerFamily family = requireCurrentUsersFamily();
        return memberRepository.findByCustomerFamilyIdAndStatusOrderByIdAsc(family.getId(), "ACTIVE")
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerJoinedFamiliesResponse getMyFamilyMemberships() {
        IdentityUser user = requireCurrentCustomer();
        List<CustomerFamilyMembershipResponse> families = new ArrayList<>();
        for (CustomerFamilyMember member : memberRepository.findByUserIdAndStatusOrderByIdAsc(
                user.getId(), "ACTIVE")) {
            CustomerFamily family = familyRepository.findById(member.getCustomerFamilyId())
                    .filter(existing -> "ACTIVE".equals(existing.getStatus()))
                    .orElseThrow(() -> new ResourceNotFoundException("Customer family not found"));
            if (family.getOwnerUserId().equals(user.getId())) {
                continue;
            }
            IdentityUser owner = userRepository.findById(family.getOwnerUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Family owner not found"));
            families.add(new CustomerFamilyMembershipResponse(
                    family.getId(), family.getName(), owner.getId(), owner.fullName(), family.getStatus(),
                    memberRepository.findGrantedMerchantNamesByFamilyMemberId(member.getId())));
        }
        return new CustomerJoinedFamiliesResponse(families);
    }

    @Transactional(readOnly = true)
    public List<FamilyInvitationResponse> getMyPendingInvitations() {
        IdentityUser user = requireCurrentCustomer();
        return invitationRepository
                .findByMobileNumberAndStatusAndExpiresAtAfterOrderByCreatedAtAsc(
                        user.getMobileNumber(), "PENDING", Instant.now())
                .stream()
                .filter(invitation -> invitation.getInvitedUserId() == null
                        || invitation.getInvitedUserId().equals(user.getId()))
                .map(this::toInvitationResponse)
                .toList();
    }

    @Transactional
    public FamilyInvitationResponse respondToInvitation(Long invitationId, boolean accept) {
        IdentityUser user = requireCurrentCustomer();
        CustomerFamilyInvitation invitation = invitationRepository.findByIdForUpdate(invitationId)
                .filter(existing -> existing.getMobileNumber().equals(user.getMobileNumber()))
                .filter(existing -> existing.getInvitedUserId() == null
                        || existing.getInvitedUserId().equals(user.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Family invitation not found"));
        if (!"PENDING".equals(invitation.getStatus())) {
            throw new BusinessValidationException("This family invitation is no longer pending");
        }

        Instant now = Instant.now();
        if (!invitation.getExpiresAt().isAfter(now)) {
            throw new BusinessValidationException("This family invitation has expired");
        }

        if (accept) {
            CustomerFamily family = familyRepository.findById(invitation.getCustomerFamilyId())
                    .filter(existing -> "ACTIVE".equals(existing.getStatus()))
                    .orElseThrow(() -> new ResourceNotFoundException("Customer family not found"));
            Optional<CustomerFamilyMember> existingMember = memberRepository
                    .findByCustomerFamilyIdAndUserId(family.getId(), user.getId());
            if (existingMember.isPresent()) {
                CustomerFamilyMember member = existingMember.get();
                if ("ACTIVE".equals(member.getStatus())) {
                    throw new DuplicateResourceException("You are already a member of this family");
                }
                permissionRepository.deleteByFamilyMemberId(member.getId());
                member.reactivate(invitation.getRelationship());
                memberRepository.save(member);
            } else {
                memberRepository.save(CustomerFamilyMember.create(
                        family.getId(), user.getId(), invitation.getRelationship()));
            }
            invitation.accept(user.getId(), now);
        } else {
            invitation.reject(user.getId());
        }

        invitationRepository.save(invitation);
        return toInvitationResponse(invitation);
    }

    @Transactional
    public List<FamilyMemberResponse> addMyMembers(List<FamilyMemberRequest> requests) {
        CustomerFamily family = requireCurrentUsersFamily();
        return requests.stream().map(request -> addMember(family, request)).toList();
    }

    @Transactional
    public void removeMyMember(Long familyMemberId) {
        removeMember(requireCurrentUsersFamily().getId(), familyMemberId);
    }

    @Transactional
    public List<FamilyMemberResponse> addMembers(
            Long customerFamilyId, List<FamilyMemberRequest> requests) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);

        return requests.stream()
                .map(request -> addMember(family, request))
                .toList();
    }

    @Transactional
    public void removeMember(Long customerFamilyId, Long familyMemberId) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);
        CustomerFamilyMember member = memberRepository
                .findByIdAndCustomerFamilyId(familyMemberId, family.getId())
                .filter(existing -> "ACTIVE".equals(existing.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));
        permissionRepository.deleteByFamilyMemberId(member.getId());
        member.deactivate();
    }

    @Transactional(readOnly = true)
    public List<FamilyWalletOptionResponse> getOwnerWalletOptions(Long customerFamilyId) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);
        return walletRepository.findOwnerWalletOptions(customerFamilyId, family.getOwnerUserId())
                .stream()
                .map(this::toWalletOption)
                .toList();
    }

    @Transactional
    public void updateWalletPermissions(
            Long customerFamilyId, Long familyMemberId, List<Long> walletAccountIds) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);
        CustomerFamilyMember member = memberRepository
                .findByIdAndCustomerFamilyIdForUpdate(familyMemberId, family.getId())
                .filter(existing -> "ACTIVE".equals(existing.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));
        replaceWalletPermissions(family, member, walletAccountIds);
    }

    @Transactional(readOnly = true)
    public List<Long> getWalletPermissions(Long customerFamilyId, Long familyMemberId) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);
        CustomerFamilyMember member = memberRepository
                .findByIdAndCustomerFamilyId(familyMemberId, family.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));
        return permissionRepository.findByFamilyMemberIdOrderByWalletAccountId(member.getId())
                .stream()
                .map(CustomerFamilyMemberWalletPermission::getWalletAccountId)
                .toList();
    }

    @Transactional
    public FamilyMemberResponse update(
            Long customerFamilyId, Long familyMemberId, FamilyMemberRequest request) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);

        CustomerFamilyMember member = memberRepository
                .findByIdAndCustomerFamilyId(familyMemberId, customerFamilyId)
                .filter(existing -> "ACTIVE".equals(existing.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));

        IdentityUser user = userRepository.findById(member.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));

        member.setRelationship(request.relation());
        if (request.walletAccountIds() != null) {
            replaceWalletPermissions(family, member, request.walletAccountIds());
        }
        return FamilyMemberResponse.from(member.getUserId(), member, user);
    }

    private FamilyMemberResponse addMember(CustomerFamily family, FamilyMemberRequest request) {
        String mobile = mobileNumberNormalizer.normalize(request.mobNo());

        Optional<IdentityUser> existingUser = userRepository.findByMobileNumber(mobile);
        IdentityUser memberUser = existingUser.map(this::requireAddableUser).orElse(null);
        if (memberUser != null && memberUser.getId().equals(family.getOwnerUserId())) {
            throw new BusinessValidationException("You cannot add yourself as a family member");
        }
        if (request.walletAccountIds() != null && !request.walletAccountIds().isEmpty()) {
            throw new BusinessValidationException(
                    "Wallet access can only be granted after the family invitation is accepted");
        }

        if (memberUser != null) {
            Optional<CustomerFamilyMember> existingMember = memberRepository
                    .findByCustomerFamilyIdAndUserId(family.getId(), memberUser.getId());
            if (existingMember.isPresent() && "ACTIVE".equals(existingMember.get().getStatus())) {
                throw new DuplicateResourceException("This user is already a family member");
            }
        }

        Instant now = Instant.now();
        invitationRepository.expirePendingInvitations(family.getId(), mobile, now);
        if (invitationRepository.existsByCustomerFamilyIdAndMobileNumberAndStatusAndExpiresAtAfter(
                family.getId(), mobile, "PENDING", now)) {
            throw new DuplicateResourceException("A family invitation is already pending for this customer");
        }
        CustomerFamilyInvitation invitation = CustomerFamilyInvitation.create(
                family.getId(), family.getOwnerUserId(), mobile, request.relation(),
                now.plus(INVITATION_LIFETIME));
        if (memberUser != null) {
            invitation.addressTo(memberUser.getId());
        }
        invitationRepository.saveAndFlush(invitation);
        if (memberUser == null) {
            IdentityUser owner = userRepository.findById(family.getOwnerUserId())
                    .orElseThrow(() -> new ResourceNotFoundException("Family owner not found"));
            invitationSmsSender.send(mobile, owner.fullName());
        }
        return FamilyMemberResponse.invited(
                invitation.getId(),
                memberUser == null ? request.name() : memberUser.fullName(),
                mobile,
                request.relation(),
                memberUser == null ? request.email() : memberUser.getEmail());
    }

    private void replaceWalletPermissions(
            CustomerFamily family, CustomerFamilyMember member, List<Long> requestedWalletIds) {
        Set<Long> uniqueWalletIds = validateWalletIds(family, requestedWalletIds);

        permissionRepository.deleteByFamilyMemberId(member.getId());
        permissionRepository.saveAll(uniqueWalletIds.stream()
                .map(walletId -> CustomerFamilyMemberWalletPermission.grant(member.getId(), walletId))
                .toList());
    }

    private Set<Long> validateWalletIds(CustomerFamily family, List<Long> requestedWalletIds) {
        List<Long> walletIds = requestedWalletIds == null ? List.of() : requestedWalletIds;
        Set<Long> uniqueWalletIds = walletIds.stream().collect(Collectors.toSet());
        if (uniqueWalletIds.size() != walletIds.size()) {
            throw new BusinessValidationException("Wallet account IDs must not contain duplicates");
        }

        List<CustomerWalletAccount> ownerWallets = walletIds.isEmpty()
                ? List.of()
                : walletRepository.findByIdInAndCustomerIdAndStatus(
                        walletIds, family.getOwnerUserId(), "ACTIVE");
        if (ownerWallets.size() != uniqueWalletIds.size()) {
            throw new BusinessValidationException(
                    "Every shared wallet must be an active wallet owned by the family owner");
        }
        return uniqueWalletIds;
    }

    private FamilyWalletOptionResponse toWalletOption(FamilyWalletOptionProjection wallet) {
        return new FamilyWalletOptionResponse(
                wallet.getWalletAccountId(),
                wallet.getMerchantId(),
                wallet.getMerchantCode(),
                wallet.getBusinessName(),
                wallet.getAccountType(),
                wallet.getBalance(),
                wallet.getCurrency());
    }

    private CustomerFamily requireOwnedFamily(Long customerFamilyId) {
        return familyRepository
                .findByIdAndOwnerUserId(customerFamilyId, SecurityUtils.currentUserId())
                .filter(family -> "ACTIVE".equals(family.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Customer family not found"));
    }

    private CustomerFamily requireCurrentUsersFamily() {
        return familyRepository
                .findByOwnerUserId(SecurityUtils.currentUserId())
                .filter(family -> "ACTIVE".equals(family.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Customer family not found"));
    }

    private IdentityUser requireAddableUser(IdentityUser user) {
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessValidationException("This account cannot be added as a family member");
        }
        if (!customerRepository.existsByUserId(user.getId())) {
            throw new BusinessValidationException("Only registered customers can be added as family members");
        }
        return user;
    }

    private IdentityUser requireCurrentCustomer() {
        Long userId = SecurityUtils.currentUserId();
        if (!customerRepository.existsByUserId(userId)) {
            throw new ResourceNotFoundException("Customer account not found");
        }
        return userRepository.findById(userId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account not found"));
    }

    private FamilyInvitationResponse toInvitationResponse(CustomerFamilyInvitation invitation) {
        CustomerFamily family = familyRepository.findById(invitation.getCustomerFamilyId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer family not found"));
        IdentityUser owner = userRepository.findById(invitation.getInvitedByUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Family owner not found"));
        return new FamilyInvitationResponse(
                invitation.getId(),
                family.getId(),
                family.getName(),
                owner.getId(),
                owner.fullName(),
                owner.getMobileNumber(),
                invitation.getRelationship(),
                invitation.getStatus(),
                invitation.getExpiresAt());
    }

    private FamilyMemberResponse toResponse(CustomerFamilyMember member) {
        IdentityUser user = userRepository.findById(member.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));
        return FamilyMemberResponse.from(member.getUserId(), member, user);
    }
}