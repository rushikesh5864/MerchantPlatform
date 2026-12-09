package com.merchantplatform.customer.service;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.dto.FamilyMemberRequest;
import com.merchantplatform.customer.dto.FamilyMemberResponse;
import com.merchantplatform.customer.dto.CustomerFamilyResponse;
import com.merchantplatform.customer.entity.CustomerFamily;
import com.merchantplatform.customer.entity.CustomerFamilyMember;
import com.merchantplatform.customer.repository.CustomerFamilyMemberRepository;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class CustomerFamilyService {

    private final CustomerFamilyRepository familyRepository;
    private final CustomerFamilyMemberRepository memberRepository;
    private final CustomerRepository customerRepository;
    private final IdentityUserRepository userRepository;
    private final CustomerProfileService customerProfileService;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final RoleAssignmentService roleAssignmentService;

    public CustomerFamilyService(
            CustomerFamilyRepository familyRepository,
            CustomerFamilyMemberRepository memberRepository,
            CustomerRepository customerRepository,
            IdentityUserRepository userRepository,
            CustomerProfileService customerProfileService,
            MobileNumberNormalizer mobileNumberNormalizer,
            RoleAssignmentService roleAssignmentService) {
        this.familyRepository = familyRepository;
        this.memberRepository = memberRepository;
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
        member.deactivate();
    }

    @Transactional
    public FamilyMemberResponse update(
            Long customerFamilyId, Long familyMemberId, FamilyMemberRequest request) {
        requireOwnedFamily(customerFamilyId);

        CustomerFamilyMember member = memberRepository
                .findByIdAndCustomerFamilyId(familyMemberId, customerFamilyId)
                .filter(existing -> "ACTIVE".equals(existing.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));

        IdentityUser user = userRepository.findById(member.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));

        member.setRelationship(request.relation());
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
            return FamilyMemberResponse.from(
                    member.getUserId(), memberRepository.save(member), memberUser);
        }

        CustomerFamilyMember member = memberRepository.save(
                CustomerFamilyMember.create(family.getId(), memberUser.getId(), request.relation()));

        return FamilyMemberResponse.from(member.getUserId(), member, memberUser);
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