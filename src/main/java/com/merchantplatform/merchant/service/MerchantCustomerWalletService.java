package com.merchantplatform.merchant.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.InvalidTransactionException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.merchant.dto.CustomerWalletTopUpRequest;
import com.merchantplatform.merchant.dto.CustomerWalletTopUpResponse;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.entity.CustomerMerchantCustomer;
import com.merchantplatform.wallet.entity.CustomerWalletAccount;
import com.merchantplatform.customer.service.CustomerWalletTransaction;
import com.merchantplatform.wallet.entity.MerchantWallet;
import com.merchantplatform.wallet.repository.CustomerMerchantCustomerRepository;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;
import com.merchantplatform.wallet.repository.CustomerWalletTransactionRepository;
import com.merchantplatform.wallet.repository.MerchantWalletRepository;
import com.merchantplatform.wallet.repository.MerchantWalletTransactionRepository;
import com.merchantplatform.wallet.service.WalletTransactionNumberGenerator;

@Slf4j
@Service
public class MerchantCustomerWalletService {

    private static final String WALLET_CREDIT = "WALLET_CREDIT";
    private static final BigDecimal MAX_BALANCE = new BigDecimal("999999999999999.9999");
    private final MerchantAccessService accessService;
    private final IdentityUserRepository identityUserRepository;
    private final CustomerRepository customerRepository;
    private final CustomerMerchantCustomerRepository relationshipRepository;
    private final CustomerWalletAccountRepository customerWalletRepository;
    private final MerchantWalletRepository merchantWalletRepository;
    private final CustomerWalletTransactionRepository customerTransactionRepository;
    private final MerchantWalletTransactionRepository merchantTransactionRepository;

    public MerchantCustomerWalletService(MerchantAccessService accessService,
                                         IdentityUserRepository identityUserRepository,
                                         CustomerRepository customerRepository,
                                         CustomerMerchantCustomerRepository relationshipRepository,
                                         CustomerWalletAccountRepository customerWalletRepository,
                                         MerchantWalletRepository merchantWalletRepository,
                                         CustomerWalletTransactionRepository customerTransactionRepository,
                                         MerchantWalletTransactionRepository merchantTransactionRepository) {
        this.accessService = accessService;
        this.identityUserRepository = identityUserRepository;
        this.customerRepository = customerRepository;
        this.relationshipRepository = relationshipRepository;
        this.customerWalletRepository = customerWalletRepository;
        this.merchantWalletRepository = merchantWalletRepository;
        this.customerTransactionRepository = customerTransactionRepository;
        this.merchantTransactionRepository = merchantTransactionRepository;
    }

    @Transactional
    public CustomerWalletTopUpResponse topUp(Long merchantId, Long customerUserId,
                                             UUID idempotencyKey, CustomerWalletTopUpRequest request) {
        accessService.requirePermissionOnActiveMerchant(merchantId, WALLET_CREDIT);
        BigDecimal amount = normalizedAmount(request.amount());
        BigDecimal promotionalBonus = normalizedPromotionalBonus(request.promotionalBonus());
        BigDecimal totalCredited = amount.add(promotionalBonus);
        Long actorId = SecurityUtils.currentUserId();

        // remove validation
        IdentityUser customerUser = identityUserRepository.findById(customerUserId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        relationshipRepository.createIfAbsent(merchantId, customerUser.getId());
        CustomerMerchantCustomer relationship = relationshipRepository.findByMerchantIdAndUserId(
                        merchantId, customerUser.getId())
                .orElseThrow(() -> new IllegalStateException("Customer association was not created"));
        if (!"ACTIVE".equals(relationship.getStatus())) {
            throw new BusinessValidationException("Customer is not active for this merchant");
        }

        customerWalletRepository.createIfAbsent(merchantId, customerUser.getId());
        CustomerWalletAccount customerWallet = customerWalletRepository.findForUpdate(merchantId, customerUser.getId())
                .orElseThrow(() -> new IllegalStateException("Customer wallet was not created"));
        if (!"ACTIVE".equals(customerWallet.getStatus())) {
            throw new BusinessValidationException("Customer wallet is not active");
        }

        MerchantWallet merchantWallet = merchantWalletRepository.findByMerchantIdForUpdate(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));
        if (!"ACTIVE".equals(merchantWallet.getStatus())) {
            throw new BusinessValidationException("Merchant wallet is not active");
        }

        var existingTransaction = customerTransactionRepository
                .findByPerformedByUserIdAndIdempotencyKey(actorId, idempotencyKey);
        if (existingTransaction.isPresent()) {
            return replay(existingTransaction.get(), merchantId, customerUserId, customerWallet,
                    idempotencyKey, amount, promotionalBonus, request.paymentMethod().name());
        }

        BigDecimal customerBefore = customerWallet.getBalance();
        BigDecimal merchantBefore = merchantWallet.getWalletBalance();
        BigDecimal customerAfterAmount = checkedBalance(customerBefore, amount);
        BigDecimal merchantAfterAmount = checkedBalance(merchantBefore, amount);
        BigDecimal customerAfter = checkedBalance(customerAfterAmount, promotionalBonus);
        BigDecimal merchantAfter = checkedBalance(merchantAfterAmount, promotionalBonus);
        customerWallet.credit(totalCredited);
        merchantWallet.creditWalletBalance(totalCredited);

        String transactionNumber = WalletTransactionNumberGenerator.generate(merchantId, customerUser.getId());

        String promotionalBonusTransactionNumber = promotionalBonus.signum() > 0
                ? transactionNumber + "-BONUS" : null;
//        String promotionalBonusTransactionNumber = promotionalBonus.signum() > 0
//                ? WalletTransactionNumberGenerator.generate(merchantId, customerUser.getId()) : null;

        Instant actualCreatedAt = Instant.now();
        Instant actualExpiresAt = LocalDateTime.ofInstant(actualCreatedAt, ZoneOffset.UTC)
                .plusYears(1).toInstant(ZoneOffset.UTC);
        customerTransactionRepository.save(CustomerWalletTransaction.credit(customerWallet.getId(),
                transactionNumber, amount, customerBefore, customerAfterAmount, actorId, idempotencyKey,
                actualCreatedAt, actualExpiresAt));
        merchantTransactionRepository.save(MerchantWalletTransaction.credit(merchantWallet.getId(),
                transactionNumber, request.paymentMethod().name(), amount, merchantBefore, merchantAfterAmount,
                actorId, customerWallet.getId(), idempotencyKey, actualCreatedAt, actualExpiresAt));
        if (promotionalBonus.signum() > 0) {
            Instant bonusCreatedAt = Instant.now();
            Instant bonusExpiresAt = LocalDateTime.ofInstant(bonusCreatedAt, ZoneOffset.UTC)
                    .plusYears(1).toInstant(ZoneOffset.UTC);
            UUID bonusIdempotencyKey = bonusIdempotencyKey(idempotencyKey);

            customerTransactionRepository.save(CustomerWalletTransaction.promotionalCredit(customerWallet.getId(),
                     promotionalBonus, customerAfterAmount, customerAfter, actorId,
                    promotionalBonusTransactionNumber, bonusCreatedAt, bonusExpiresAt, bonusIdempotencyKey));
            merchantTransactionRepository.save(MerchantWalletTransaction.promotionalCredit(merchantWallet.getId(),
                    request.paymentMethod().name(), promotionalBonus,
                    merchantAfterAmount, merchantAfter, actorId, customerWallet.getId(), promotionalBonusTransactionNumber,
                    bonusCreatedAt, bonusExpiresAt, bonusIdempotencyKey));
        }
        customerWalletRepository.flush();
        merchantWalletRepository.flush();
        customerTransactionRepository.flush();
        merchantTransactionRepository.flush();

        log.info("Customer wallet top-up {} for merchant {} and customer user {} by user {}",
                transactionNumber, merchantId, customerUser.getId(), actorId);
        return new CustomerWalletTopUpResponse(transactionNumber, promotionalBonusTransactionNumber, merchantId,
                customerUser.getId(), customerWallet.getId(), amount, promotionalBonus, totalCredited,
                customerWallet.getCurrency(), customerBefore, customerAfter, merchantBefore, merchantAfter,
                "CREDIT", request.paymentMethod().name());
    }

    private CustomerWalletTopUpResponse replay(CustomerWalletTransaction existing, Long merchantId,
                                               Long customerUserId, CustomerWalletAccount customerWallet,
                                               UUID idempotencyKey, BigDecimal amount, BigDecimal promotionalBonus,
                                               String paymentMethod) {
        if (!"CUSTOMER_WALLET_TOP_UP".equals(existing.getReferenceType())
                || !idempotencyKey.equals(existing.getIdempotencyKey())
                || !merchantId.equals(customerWallet.getMerchantId())
                || !customerUserId.equals(customerWallet.getCustomerId())
                || amount.compareTo(existing.getAmount()) != 0) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different top-up");
        }

        MerchantWalletTransaction merchantTransaction = merchantTransactionRepository
                .findByTransactionNumber(existing.getTransactionNumber())
                .orElseThrow(() -> new IllegalStateException("Paired merchant transaction is missing"));
        if (!idempotencyKey.equals(merchantTransaction.getIdempotencyKey())
                || !paymentMethod.equals(merchantTransaction.getPaymentMethod())) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different top-up");
        }

        var bonusTransaction = customerTransactionRepository
                .findByTransactionReferenceNumberAndReferenceType(existing.getTransactionNumber(),
                        "CUSTOMER_WALLET_PROMOTIONAL_BONUS");
        UUID expectedBonusKey = bonusIdempotencyKey(idempotencyKey);
        if (bonusTransaction.isPresent()
                && !expectedBonusKey.equals(bonusTransaction.get().getIdempotencyKey())) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different top-up");
        }
        BigDecimal storedBonus = bonusTransaction.map(CustomerWalletTransaction::getAmount)
                .orElse(BigDecimal.ZERO.setScale(4));
        if (promotionalBonus.compareTo(storedBonus) != 0) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different top-up");
        }

        MerchantWalletTransaction merchantBonusTransaction = null;
        if (bonusTransaction.isPresent()) {
            merchantBonusTransaction = merchantTransactionRepository
                    .findByTransactionNumber(bonusTransaction.get().getTransactionNumber())
                    .orElseThrow(() -> new IllegalStateException("Paired merchant bonus transaction is missing"));
            if (!expectedBonusKey.equals(merchantBonusTransaction.getIdempotencyKey())) {
                throw new IllegalStateException("Customer and merchant bonus idempotency keys do not match");
            }
        }
        BigDecimal customerAfter = bonusTransaction.map(CustomerWalletTransaction::getBalanceAfter)
                .orElse(existing.getBalanceAfter());
        BigDecimal merchantAfter = merchantBonusTransaction == null
                ? merchantTransaction.getBalanceAfter() : merchantBonusTransaction.getBalanceAfter();
        return new CustomerWalletTopUpResponse(existing.getTransactionNumber(),
                bonusTransaction.map(CustomerWalletTransaction::getTransactionNumber).orElse(null),
                merchantId, customerUserId, customerWallet.getId(), existing.getAmount(), storedBonus,
                existing.getAmount().add(storedBonus), customerWallet.getCurrency(), existing.getBalanceBefore(),
                customerAfter, merchantTransaction.getBalanceBefore(), merchantAfter, "CREDIT", paymentMethod);
    }


    private static UUID bonusIdempotencyKey(UUID idempotencyKey) {
        return UUID.nameUUIDFromBytes((idempotencyKey + "-BONUS").getBytes(StandardCharsets.UTF_8));
    }

    private static BigDecimal normalizedPromotionalBonus(BigDecimal promotionalBonus) {
        if (promotionalBonus == null) {
            return BigDecimal.ZERO.setScale(4);
        }
        if (promotionalBonus.signum() < 0 || promotionalBonus.scale() > 4
                || promotionalBonus.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Promotional bonus must be non-negative and fit numeric(19,4)");
        }
        return promotionalBonus.setScale(4);
    }

    private static BigDecimal normalizedAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 4 || amount.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Amount must be positive and fit numeric(19,4)");
        }
        return amount.setScale(4);
    }

    private static BigDecimal checkedBalance(BigDecimal current, BigDecimal amount) {
        BigDecimal result = current.add(amount);
        if (result.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Wallet balance exceeds numeric(19,4)");
        }
        return result;
    }
}
