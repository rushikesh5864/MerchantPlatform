package com.merchantplatform.merchant.service;

import com.merchantplatform.merchant.dto.*;
import com.merchantplatform.merchant.entity.*;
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
import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.common.util.LogMasking;
import com.merchantplatform.identity.RoleCodes;
import com.merchantplatform.identity.dto.AuthTokenResponse;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.OtpPurpose;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.enums.UserType;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.service.AuthService;
import com.merchantplatform.identity.service.AuthSessionFactory;
import com.merchantplatform.identity.service.MobileNumberNormalizer;
import com.merchantplatform.identity.service.OtpService;
import com.merchantplatform.identity.service.RoleAssignmentService;
import com.merchantplatform.merchant.config.MerchantProperties;
import com.merchantplatform.merchant.enums.MerchantStatus;
import com.merchantplatform.merchant.enums.StaffStatus;
import com.merchantplatform.merchant.repository.MerchantAddressRepository;
import com.merchantplatform.merchant.repository.MerchantCategoryRepository;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.merchant.repository.MerchantStaffRepository;
import com.merchantplatform.qr.service.QrCodeService;
import com.merchantplatform.wallet.service.MerchantWalletService;

import java.time.Instant;
import java.util.List;

/**
 * Merchant registration creates the merchant's wallet and QR code in the registration transaction. With
 * {@code app.merchant.auto-approve=true} the merchant is ACTIVE at once; otherwise it starts PENDING until a
 * platform administrator approves it.
 * <ul>
 *   <li>New owner: login account (OTP-verified mobile) + merchant in one transaction.</li>
 *   <li>Existing signed-in user (for example a customer): adds a business to their account.</li>
 * </ul>
 * The owner gets the global MERCHANT_USER role and a {@code merchant_staff} row with role MERCHANT_OWNER.
 */
@Slf4j
@Service
public class MerchantRegistrationService {

    private static final int MAX_CODE_ATTEMPTS = 5;

    private final IdentityUserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final MerchantCategoryRepository categoryRepository;
    private final MerchantAddressRepository addressRepository;
    private final MerchantStaffRepository staffRepository;
    private final MerchantCodeGenerator codeGenerator;
    private final MerchantQueryService merchantQueryService;
    private final AuthService authService;
    private final OtpService otpService;
    private final RoleAssignmentService roleAssignmentService;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final PasswordEncoder passwordEncoder;
    private final AuthSessionFactory sessionFactory;
    private final AuditService auditService;
    private final MerchantWalletService merchantWalletService;
    private final QrCodeService qrCodeService;
    private final MerchantProperties merchantProperties;


    public MerchantRegistrationService(IdentityUserRepository userRepository, MerchantRepository merchantRepository,
                                       MerchantCategoryRepository categoryRepository,
                                       MerchantAddressRepository addressRepository,
                                       MerchantStaffRepository staffRepository, MerchantCodeGenerator codeGenerator,
                                       MerchantQueryService merchantQueryService, AuthService authService,
                                       OtpService otpService, RoleAssignmentService roleAssignmentService,
                                       MobileNumberNormalizer mobileNumberNormalizer, PasswordEncoder passwordEncoder,
                                       AuthSessionFactory sessionFactory, AuditService auditService,
                                       MerchantWalletService merchantWalletService, QrCodeService qrCodeService,
                                       MerchantProperties merchantProperties) {
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.categoryRepository = categoryRepository;
        this.addressRepository = addressRepository;
        this.staffRepository = staffRepository;
        this.codeGenerator = codeGenerator;
        this.merchantQueryService = merchantQueryService;
        this.authService = authService;
        this.otpService = otpService;
        this.roleAssignmentService = roleAssignmentService;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.passwordEncoder = passwordEncoder;
        this.sessionFactory = sessionFactory;
        this.auditService = auditService;
        this.merchantWalletService = merchantWalletService;
        this.qrCodeService = qrCodeService;
        this.merchantProperties = merchantProperties;
    }

    @Transactional
    public MerchantRegistrationResponse registerNewOwner(MerchantRegistrationRequest request) {
        String mobile = mobileNumberNormalizer.normalize(request.mobileNumber());
        String email = AuthService.normalizeEmail(request.email());
        authService.ensureMobileAndEmailAvailable(mobile, email);
        // Validate the business before consuming the OTP, so a typo does not cost the code.
        MerchantCategory category = requireCategory(request.business().categoryCode());
        String businessMobile = businessMobile(request.business(), mobile);
//        otpService.verifyOrThrow(mobile, OtpPurpose.REGISTER, request.otp());

        IdentityUser owner = userRepository.saveAndFlush(IdentityUser.create(mobile, request.firstName().strip(),
                AuthService.blankToNull(request.lastName()), email, passwordEncoder.encode(request.password()),
                UserType.MERCHANT, UserStatus.ACTIVE));
        auditService.record(AuditEntry.of(owner.getId(), AuditAction.USER_REGISTERED, AuditAction.ENTITY_USER, owner.getId()));
        Merchant merchant = createMerchant(owner.getId(), category, businessMobile, request.business());
        log.info("Merchant {} registered with new owner user {} ({})", merchant.getId(), owner.getId(),
                LogMasking.maskMobile(mobile));

        AuthTokenResponse session = sessionFactory.create(owner);
        return new MerchantRegistrationResponse(session, merchantQueryService.toResponse(merchant));
    }

    @Transactional
    public MerchantResponse registerForExistingUser(Long userId, BusinessDetailsRequest request) {
        IdentityUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        MerchantCategory category = requireCategory(request.categoryCode());
        Merchant merchant = createMerchant(user.getId(), category, businessMobile(request, user.getMobileNumber()), request);
        log.info("Merchant {} registered by existing user {}", merchant.getId(), user.getId());
        return merchantQueryService.toResponse(merchant);
    }

    private Merchant createMerchant(Long ownerUserId, MerchantCategory category, String businessMobile,
                                    BusinessDetailsRequest business) {
        Merchant merchant = merchantRepository.saveAndFlush(Merchant.register(ownerUserId, category.getId(),
                business.businessName().strip(), AuthService.blankToNull(business.businessDescription()),
                businessMobile, AuthService.normalizeEmail(business.businessEmail()), uniqueMerchantCode(),
                business.reviewRatingLink()));
        AddressRequest address = business.address();
        if (address != null) {
            addressRepository.save(MerchantAddress.primary(merchant.getId(), address.addressLine1().strip(),
                    AuthService.blankToNull(address.addressLine2()), address.city().strip(), address.state().strip(),
                    address.pincode().strip(), address.latitude(), address.longitude()));
        }
        staffRepository.save(MerchantStaff.of(merchant.getId(), ownerUserId, RoleCodes.MERCHANT_OWNER, StaffStatus.ACTIVE));
        roleAssignmentService.grant(ownerUserId, RoleCodes.MERCHANT_USER);
        auditService.record(new AuditEntry(ownerUserId, merchant.getId(), AuditAction.MERCHANT_REGISTERED,
                AuditAction.ENTITY_MERCHANT, merchant.getId(), null, null));
        boolean walletOpened = merchantWalletService.openIfAbsent(merchant.getId());
        qrCodeService.createForMerchant(merchant);
        if (merchantProperties.autoApprove()) {
            merchant.setStatus(MerchantStatus.ACTIVE);
            auditService.record(new AuditEntry(ownerUserId, merchant.getId(), AuditAction.MERCHANT_STATUS_CHANGED,
                    AuditAction.ENTITY_MERCHANT, merchant.getId(), "{\"status\":\"PENDING\"}",
                    "{\"status\":\"ACTIVE\",\"autoApproved\":true,\"walletOpened\":" + walletOpened + "}"));
        }
        return merchant;
    }

    private MerchantCategory requireCategory(String code) {
        return categoryRepository.findByCodeAndStatus(code.strip().toUpperCase(java.util.Locale.ROOT), RecordStatus.ACTIVE)
                .orElseThrow(() -> new BusinessValidationException("Unknown or inactive merchant category"));
    }

    private String businessMobile(BusinessDetailsRequest business, String ownerMobile) {
        String raw = AuthService.blankToNull(business.businessMobileNumber());
        return raw == null ? ownerMobile : mobileNumberNormalizer.normalize(raw);
    }

    private String uniqueMerchantCode() {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = codeGenerator.next();
            if (!merchantRepository.existsByMerchantCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not generate a unique merchant code");
    }

    @Transactional(readOnly = true)
    public Page<MerchantSearchResponse> searchMerchants(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        return merchantRepository.searchMerchants(search, pageable)
                .map(row -> new MerchantSearchResponse(
                        row.getMerchantCode(),
                        row.getBusinessName(),
                        row.getBusinessDescription(),
                        row.getMobileNumber(),
                        row.getStatus()));
    }

    @Transactional(readOnly = true)
    public Page<MerchantDetailsDto> getAllMerchantDetails(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        return merchantRepository.findAll(pageable)
                .map(this::toMerchantResponse);
    }

    private MerchantDetailsDto toMerchantResponse(Merchant merchant) {

        MerchantDetailsDto response = new MerchantDetailsDto();

        response.setMerchantCode(merchant.getMerchantCode());
        response.setBusinessName(merchant.getBusinessName());
        response.setBusinessDescription(merchant.getBusinessDescription());
        response.setMobileNumber(merchant.getMobileNumber());
        response.setEmail(merchant.getEmail());
        response.setStatus(merchant.getStatus());
        response.setId(merchant.getId());
        response.setCategoryId(merchant.getCategoryId());
        response.setOwnerUserId(merchant.getOwnerUserId());

        return response;
    }

    @Transactional(readOnly = true)
    public Page<MerchantCategoryDetailsDto> getMerchantDetailsByCategoryCode(String categoryCode, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<MerchantCategoryDetailsDto>  merchantCategoryDetailsDto = merchantRepository.getMerchantDetailsByCategoryCode(categoryCode, pageable);
        return merchantCategoryDetailsDto;
    }

    public MerchantDetailsDto deleteMerchant(Long merchantId) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new RuntimeException("Merchant not found for merchantId: " + merchantId));

        merchant.setStatus(MerchantStatus.INACTIVE);
        merchant.setUpdatedAt(Instant.now());
        merchantRepository.save(merchant);
        return toMerchantResponse(merchant);
    }

    public MerchantResponse updateMerchant(MerchantDto request) {
        if (request.getMerchantId() != null) {
            Merchant existingMerchant = merchantRepository.findById(request.getMerchantId())
                    .orElseThrow(() -> new RuntimeException("Merchant not found for update : " + request.getMerchantId()));

            existingMerchant.setCategoryId(request.getCategoryId());
            existingMerchant.setOwnerUserId(request.getOwnerId());
            existingMerchant.setBusinessName(request.getBusinessName());
            existingMerchant.setBusinessDescription(request.getBusinessDescription());
            existingMerchant.setUpdatedAt(Instant.now());
            existingMerchant.setStatus(request.getStatus());
            existingMerchant.setEmail(request.getEmail());
            existingMerchant.setQrCodePath(request.getQrCodePath());
            existingMerchant.setMerchantCode(request.getMerchantCode());
            existingMerchant.setMobileNumber(request.getMobileNumber());

            merchantRepository.save(existingMerchant);
            log.info("Merchant {} updated successfully for : code {}, name {}", existingMerchant.getId(),
                    existingMerchant.getMerchantCode(), existingMerchant.getBusinessName());
            return merchantQueryService.toResponse(existingMerchant);
        }
    else{
            throw new RuntimeException("Invalid merchant update request");
        }
    }
}