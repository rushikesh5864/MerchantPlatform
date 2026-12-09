package com.merchantplatform.customer.service;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.dto.FamilyMemberRequest;
import com.merchantplatform.customer.dto.FamilyMemberResponse;
import com.merchantplatform.customer.dto.CustomerFamilyResponse;
import com.merchantplatform.customer.dto.FamilyWalletOptionResponse;
import com.merchantplatform.customer.entity.CustomerFamily;
import com.merchantplatform.customer.entity.CustomerFamilyMember;
import com.merchantplatform.customer.entity.CustomerFamilyMemberWalletPermission;
import com.merchantplatform.customer.repository.CustomerFamilyMemberRepository;
import com.merchantplatform.customer.repository.CustomerFamilyMemberWalletPermissionRepository;
import com.merchantplatform.customer.repository.CustomerFamilyRepository;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.service.AuthService;
import com.merchantplatform.identity.service.MobileNumberNormalizer;
import com.merchantplatform.identity.service.RoleAssignmentService;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.entity.CustomerWalletAccount;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;
import com.merchantplatform.wallet.repository.FamilyWalletOptionProjection;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CustomerFamilyService {

    private final CustomerFamilyRepository familyRepository;
    private final CustomerFamilyMemberRepository memberRepository;
    private final CustomerFamilyMemberWalletPermissionRepository permissionRepository;
    private final CustomerWalletAccountRepository walletRepository;
    private final CustomerRepository customerRepository;
    private final IdentityUserRepository userRepository;
    private final CustomerProfileService customerProfileService;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final RoleAssignmentService roleAssignmentService;

    public CustomerFamilyService(
            CustomerFamilyRepository familyRepository,
            CustomerFamilyMemberRepository memberRepository,
            CustomerFamilyMemberWalletPermissionRepository permissionRepository,
            CustomerWalletAccountRepository walletRepository,
            CustomerRepository customerRepository,
            IdentityUserRepository userRepository,
            CustomerProfileService customerProfileService,
            MobileNumberNormalizer mobileNumberNormalizer,
            RoleAssignmentService roleAssignmentService) {
        this.familyRepository = familyRepository;
        this.memberRepository = memberRepository;
        this.permissionRepository = permissionRepository;
        this.walletRepository = walletRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.customerProfileService = customerProfileService;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.roleAssignmentService = roleAssignmentService;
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

        IdentityUser memberUser = userRepository.findByMobileNumber(mobile)
                .map(this::requireAddableUser)
                .orElseGet(() -> createCustomer(request, mobile));

        if (memberUser.getId().equals(family.getOwnerUserId())) {
            throw new BusinessValidationException("You cannot add yourself as a family member");
        }
        Optional<CustomerFamilyMember> existingMember = memberRepository
                .findByCustomerFamilyIdAndUserId(family.getId(), memberUser.getId());
        if (existingMember.isPresent()) {
            CustomerFamilyMember member = existingMember.get();
            if ("ACTIVE".equals(member.getStatus())) {
                throw new DuplicateResourceException("This user is already a family member");
            }
            member.reactivate(request.relation());
            replaceWalletPermissions(family, member, request.walletAccountIds());
            return FamilyMemberResponse.from(
                    member.getUserId(), memberRepository.save(member), memberUser);
        }

        CustomerFamilyMember member = memberRepository.save(
                CustomerFamilyMember.create(family.getId(), memberUser.getId(), request.relation()));
        replaceWalletPermissions(family, member, request.walletAccountIds());

        return FamilyMemberResponse.from(member.getUserId(), member, memberUser);
    }

    private void replaceWalletPermissions(
            CustomerFamily family, CustomerFamilyMember member, List<Long> requestedWalletIds) {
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

        permissionRepository.deleteByFamilyMemberId(member.getId());
        permissionRepository.saveAll(walletIds.stream()
                .map(walletId -> CustomerFamilyMemberWalletPermission.grant(member.getId(), walletId))
                .toList());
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

    private IdentityUser createCustomer(FamilyMemberRequest request, String mobile) {
        String email = AuthService.normalizeEmail(request.email());
        if (email != null && userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email is already registered");
        }

        String name = request.name().strip();
        String[] parts = splitName(name);
        String gender = AuthService.blankToNull(request.gender());

        IdentityUser user = userRepository.saveAndFlush(IdentityUser.create(
                mobile, parts[0], parts[1], email, null,
                UserType.CUSTOMER, UserStatus.ACTIVE));

        roleAssignmentService.grant(user.getId(), RoleCodes.CUSTOMER);
        customerProfileService.createForUser(user.getId(), name, null, null, null, gender);
        return user;
    }

    private static String[] splitName(String name) {
        if (name.length() <= 100) {
            return new String[] { name, null };
        }
        int splitAt = name.lastIndexOf(' ', 99);
        if (splitAt < 1) {
            throw new BusinessValidationException(
                    "Name cannot exceed 100 characters before the last name");
        }
        return new String[] { name.substring(0, splitAt), name.substring(splitAt + 1) };
    }

    private FamilyMemberResponse toResponse(CustomerFamilyMember member) {
        IdentityUser user = userRepository.findById(member.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));
        return FamilyMemberResponse.from(member.getUserId(), member, user);
    }
}