package com.merchantplatform.customer.service;

import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.DuplicateResourceException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.dto.FamilyMemberRequest;
import com.merchantplatform.customer.dto.FamilyMemberResponse;
import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.entity.CustomerFamily;
import com.merchantplatform.customer.entity.CustomerFamilyMember;
import com.merchantplatform.customer.repository.CustomerFamilyMemberRepository;
import com.merchantplatform.customer.repository.CustomerFamilyRepository;
import com.merchantplatform.customer.service.CustomerProfileService;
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
    private final IdentityUserRepository userRepository;
    private final CustomerProfileService customerProfileService;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final RoleAssignmentService roleAssignmentService;

    public CustomerFamilyService(
            CustomerFamilyRepository familyRepository,
            CustomerFamilyMemberRepository memberRepository,
            IdentityUserRepository userRepository,
            CustomerProfileService customerProfileService,
            MobileNumberNormalizer mobileNumberNormalizer,
            RoleAssignmentService roleAssignmentService) {
        this.familyRepository = familyRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.customerProfileService = customerProfileService;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.roleAssignmentService = roleAssignmentService;
    }

//    @Transactional
//    public FamilyMemberResponse add(FamilyMemberRequest request) {
//        Customer customer = requireOwnedCustomer(request.customerId());
//        CustomerFamily family = requireFamily(customer);
//        String mobile = mobileNumberNormalizer.normalize(request.mobNo());
//
//        IdentityUser user = userRepository.findByMobileNumber(mobile)
//                .map(this::requireAddableUser)
//                .orElseGet(() -> createCustomer(request, mobile));
//
//        if (user.getId().equals(customer.getUserId())) {
//            throw new BusinessValidationException("You cannot add yourself as a family member");
//        }
//        if (memberRepository.existsByCustomerFamilyIdAndUserId(family.getId(), user.getId())) {
//            throw new DuplicateResourceException("This user is already a family member");
//        }
//
//        CustomerFamilyMember member = memberRepository.save(
//                CustomerFamilyMember.create(family.getId(), user.getId(), request.relation()));
//
//        return FamilyMemberResponse.from(request.customerId(), member, user);
//    }

    @Transactional
    public List<FamilyMemberResponse> addMembers(
            Long customerFamilyId, List<FamilyMemberRequest> requests) {
        CustomerFamily family = requireOwnedFamily(customerFamilyId);

        return requests.stream()
                .map(request -> addMember(family, request))
                .toList();
    }

    @Transactional
    public FamilyMemberResponse update(
            Long customerFamilyId, Long familyMemberId, FamilyMemberRequest request) {
        requireOwnedFamily(customerFamilyId);

        CustomerFamilyMember member = memberRepository
                .findByIdAndCustomerFamilyId(familyMemberId, customerFamilyId)
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));

        IdentityUser user = userRepository.findById(member.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Family member not found"));

        String mobile = mobileNumberNormalizer.normalize(request.mobNo());
        Optional<IdentityUser> mobileOwner = userRepository.findByMobileNumber(mobile);
        if (mobileOwner.isPresent() && !mobileOwner.get().getId().equals(user.getId())) {
            throw new DuplicateResourceException("Mobile number is already registered");
        }

        String email = AuthService.normalizeEmail(request.email());
        if (email != null && userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new DuplicateResourceException("Email is already registered");
        }

        setName(user, request.name());
        user.setMobileNumber(mobile);
        user.setEmail(email);
        user.setGender(AuthService.blankToNull(request.gender()));
        member.setRelationship(request.relation());
        customerProfileService.syncName(user.getId(), user.fullName());

        return FamilyMemberResponse.from(customerFamilyId, member, user);
    }

    private FamilyMemberResponse addMember(CustomerFamily family, FamilyMemberRequest request) {
        String mobile = mobileNumberNormalizer.normalize(request.mobNo());

        IdentityUser memberUser = userRepository.findByMobileNumber(mobile)
                .map(this::requireAddableUser)
                .orElseGet(() -> createCustomer(request, mobile));

        if (memberUser.getId().equals(family.getOwnerUserId())) {
            throw new BusinessValidationException("You cannot add yourself as a family member");
        }
        if (memberRepository.existsByCustomerFamilyIdAndUserId(family.getId(), memberUser.getId())) {
            throw new DuplicateResourceException("This user is already a family member");
        }

        CustomerFamilyMember member = memberRepository.save(
                CustomerFamilyMember.create(family.getId(), memberUser.getId(), request.relation()));

        return FamilyMemberResponse.from(family.getId(), member, memberUser);
    }

    private CustomerFamily requireOwnedFamily(Long customerFamilyId) {
        return familyRepository
                .findByIdAndOwnerUserId(customerFamilyId, SecurityUtils.currentUserId())
                .filter(family -> "ACTIVE".equals(family.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Customer family not found"));
    }

    private IdentityUser requireAddableUser(IdentityUser user) {
        if (user.getStatus() == UserStatus.INACTIVE || user.getStatus() == UserStatus.SUSPENDED) {
            throw new BusinessValidationException("This account cannot be added as a family member");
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
                UserType.CUSTOMER, UserStatus.ACTIVE, gender, null));

        roleAssignmentService.grant(user.getId(), RoleCodes.CUSTOMER);
        customerProfileService.createForUser(user.getId(), name, null, null, null, gender);
        return user;
    }

    private static void setName(IdentityUser user, String name) {
        String[] parts = splitName(name.strip());
        user.setFirstName(parts[0]);
        user.setLastName(parts[1]);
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
}