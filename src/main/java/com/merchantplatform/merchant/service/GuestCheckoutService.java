package com.merchantplatform.merchant.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.InvalidTransactionException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.customer.service.CustomerWalletTransaction;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.identity.service.MobileNumberNormalizer;
import com.merchantplatform.merchant.dto.GuestCheckoutRequest;
import com.merchantplatform.merchant.dto.GuestCheckoutResponse;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.entity.CustomerMerchantCustomer;
import com.merchantplatform.wallet.entity.CustomerWalletAccount;
import com.merchantplatform.wallet.entity.MerchantWallet;
import com.merchantplatform.wallet.repository.CustomerMerchantCustomerRepository;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;
import com.merchantplatform.wallet.repository.CustomerWalletTransactionRepository;
import com.merchantplatform.wallet.repository.MerchantWalletRepository;
import com.merchantplatform.wallet.repository.MerchantWalletTransactionRepository;

@Service
public class GuestCheckoutService {

    private static final String WALLET_CREDIT = "WALLET_CREDIT";
    private static final String GUEST_CHECKOUT = "GUEST_CHECKOUT";
    private static final String CUSTOMER_GUEST_CHECKOUT = "CUSTOMER_GUEST_CHECKOUT";
    private static final BigDecimal MAX_BALANCE = new BigDecimal("999999999999999.9999");

    private final MerchantAccessService accessService;
    private final MerchantWalletRepository merchantWalletRepository;
    private final MerchantWalletTransactionRepository transactionRepository;
    private final IdentityUserRepository identityUserRepository;
    private final CustomerRepository customerRepository;
    private final MobileNumberNormalizer mobileNumberNormalizer;
    private final CustomerMerchantCustomerRepository relationshipRepository;
    private final CustomerWalletAccountRepository customerWalletRepository;
    private final CustomerWalletTransactionRepository customerTransactionRepository;

    public GuestCheckoutService(MerchantAccessService accessService,
                                MerchantWalletRepository merchantWalletRepository,
                                MerchantWalletTransactionRepository transactionRepository,
                                IdentityUserRepository identityUserRepository,
                                CustomerRepository customerRepository,
                                MobileNumberNormalizer mobileNumberNormalizer,
                                CustomerMerchantCustomerRepository relationshipRepository,
                                CustomerWalletAccountRepository customerWalletRepository,
                                CustomerWalletTransactionRepository customerTransactionRepository) {
        this.accessService = accessService;
        this.merchantWalletRepository = merchantWalletRepository;
        this.transactionRepository = transactionRepository;
        this.identityUserRepository = identityUserRepository;
        this.customerRepository = customerRepository;
        this.mobileNumberNormalizer = mobileNumberNormalizer;
        this.relationshipRepository = relationshipRepository;
        this.customerWalletRepository = customerWalletRepository;
        this.customerTransactionRepository = customerTransactionRepository;
    }

    @Transactional
    public GuestCheckoutResponse checkout(Long merchantId, UUID idempotencyKey, GuestCheckoutRequest request) {
        MerchantAccessService.MerchantAccess access =
                accessService.requirePermissionOnActiveMerchant(merchantId, WALLET_CREDIT);
        Long actorId = SecurityUtils.currentUserId();
        BigDecimal amount = normalizedAmount(request.amount());
        IdentityUser customerUser = resolveCustomer(request.customerMobileNumber());
        String description = normalizeDescription(request.description(), customerUser != null);
        Long staffId = "MERCHANT_OWNER".equals(access.membership().getRole())
                ? null : access.membership().getId();

        merchantWalletRepository.createIfAbsent(merchantId);
        MerchantWallet wallet = merchantWalletRepository.findByMerchantIdForUpdate(merchantId)
                .orElseThrow(() -> new IllegalStateException("Merchant wallet was not created"));
        if (!"ACTIVE".equals(wallet.getStatus())) {
            throw new BusinessValidationException("Merchant wallet is not active");
        }

        var existing = transactionRepository.findByPerformedByUserIdAndIdempotencyKey(actorId, idempotencyKey);
        if (existing.isPresent()) {
            MerchantWalletTransaction transaction = existing.get();
            boolean registeredCustomerCheckout = CUSTOMER_GUEST_CHECKOUT.equals(transaction.getReferenceType());
            if ((!registeredCustomerCheckout && !GUEST_CHECKOUT.equals(transaction.getReferenceType()))
                    || registeredCustomerCheckout != (customerUser != null)
                    || !wallet.getId().equals(transaction.getMerchantWalletId())
                    || amount.compareTo(transaction.getAmount()) != 0
                    || !request.paymentMethod().name().equals(transaction.getPaymentMethod())
                    || !Objects.equals(description, transaction.getDescription())
                    || !Objects.equals(staffId, transaction.getStaffId())
                    || (registeredCustomerCheckout
                        && !Objects.equals(transaction.getReferenceId(),
                                customerWalletRepository.findForUpdate(merchantId, customerUser.getId())
                                        .map(CustomerWalletAccount::getId).orElse(null)))) {
                throw new InvalidTransactionException(HttpStatus.CONFLICT,
                        "Idempotency key was already used for a different payment");
            }
            return registeredCustomerCheckout
                    ? registeredCustomerResponse(transaction, merchantId, wallet.getCurrency())
                    : response(transaction, merchantId, wallet.getCurrency());
        }

        BigDecimal balanceBefore = wallet.getWalletBalance();
        if (wallet.getTotalSales().add(amount).compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Merchant total sales exceeds numeric(19,4)");
        }
        String transactionNumber = "GST-" + merchantId + "-" + UUID.randomUUID();
        BigDecimal balanceAfter = balanceBefore;
        if (customerUser == null) {
            wallet.recordGuestSale(amount);
        } else {
            balanceAfter = recordRegisteredCustomerCheckout(
                    merchantId, customerUser, wallet, amount, actorId, staffId,
                    idempotencyKey, balanceBefore, transactionNumber);
        }

        Instant transactionDate = Instant.now();
        MerchantWalletTransaction transaction = transactionRepository.save(customerUser == null
                ? MerchantWalletTransaction.guestCheckout(wallet.getId(), transactionNumber,
                        request.paymentMethod().name(), amount, balanceBefore, balanceAfter, actorId, staffId,
                        idempotencyKey, description, transactionDate)
                : MerchantWalletTransaction.registeredGuestCheckout(wallet.getId(), transactionNumber,
                        request.paymentMethod().name(), amount, balanceBefore, balanceAfter, actorId, staffId,
                        customerWalletRepository.findForUpdate(merchantId, customerUser.getId())
                                .orElseThrow(() -> new IllegalStateException("Customer wallet was not created"))
                                .getId(),
                        idempotencyKey, description, transactionDate));
        merchantWalletRepository.flush();
        transactionRepository.flush();
        return customerUser == null
                ? response(transaction, merchantId, wallet.getCurrency())
                : registeredCustomerResponse(transaction, merchantId, wallet.getCurrency());
    }

    private BigDecimal recordRegisteredCustomerCheckout(
            Long merchantId, IdentityUser customerUser, MerchantWallet merchantWallet, BigDecimal amount,
            Long actorId, Long staffId, UUID idempotencyKey, BigDecimal merchantBalanceBefore,
            String transactionNumber) {
        customerRepository.findByUserId(customerUser.getId())
                .filter(profile -> profile.getStatus() == RecordStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        relationshipRepository.createIfAbsent(merchantId, customerUser.getId());
        CustomerMerchantCustomer relationship = relationshipRepository
                .findForUpdate(merchantId, customerUser.getId())
                .orElseThrow(() -> new IllegalStateException("Customer association was not created"));
        if (!"ACTIVE".equals(relationship.getStatus())) {
            throw new BusinessValidationException("Customer is not active for this merchant");
        }
        customerWalletRepository.createIfAbsent(merchantId, customerUser.getId());
        CustomerWalletAccount customerWallet = customerWalletRepository
                .findForUpdate(merchantId, customerUser.getId())
                .orElseThrow(() -> new IllegalStateException("Customer wallet was not created"));
        if (!"ACTIVE".equals(customerWallet.getStatus())) {
            throw new BusinessValidationException("Customer wallet is not active");
        }
        if (!merchantWallet.getCurrency().equals(customerWallet.getCurrency())) {
            throw new BusinessValidationException("Customer and merchant wallet currencies do not match");
        }

        BigDecimal customerBalanceBefore = customerWallet.getBalance();
        BigDecimal customerBalanceCredited = checkedBalance(customerBalanceBefore, amount);
        BigDecimal merchantBalanceAfter = checkedBalance(merchantBalanceBefore, amount);
        Instant transactionDate = Instant.now();
        customerWallet.credit(amount);
        customerWallet.debit(amount);
        merchantWallet.recordGuestSale(amount);
        merchantWallet.creditWalletBalance(amount);
        customerTransactionRepository.save(CustomerWalletTransaction.registeredGuestCredit(
                customerWallet.getId(), transactionNumber + "-CREDIT", amount, customerBalanceBefore,
                customerBalanceCredited, actorId, merchantId, staffId, transactionDate));
        customerTransactionRepository.save(CustomerWalletTransaction.registeredGuestDebit(
                customerWallet.getId(), transactionNumber, amount, customerBalanceCredited,
                customerBalanceBefore, actorId, merchantId, staffId, idempotencyKey, transactionDate));
        customerWalletRepository.flush();
        customerTransactionRepository.flush();
        return merchantBalanceAfter;
    }

    private IdentityUser resolveCustomer(String rawMobileNumber) {
        if (rawMobileNumber == null) {
            return null;
        }
        if (rawMobileNumber.isBlank()) {
            throw new BusinessValidationException("Customer mobile number must not be blank");
        }
        String mobileNumber = mobileNumberNormalizer.normalize(rawMobileNumber);
        IdentityUser user = identityUserRepository.findByMobileNumber(mobileNumber)
                .filter(identity -> identity.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Registered customer not found"));
        customerRepository.findByUserId(user.getId())
                .filter(profile -> profile.getStatus() == RecordStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Registered customer not found"));
        return user;
    }

    private static GuestCheckoutResponse response(MerchantWalletTransaction transaction, Long merchantId,
                                                  String currency) {
        return new GuestCheckoutResponse(transaction.getTransactionNumber(), merchantId, true,
                transaction.getAmount(), currency, transaction.getStatus(), transaction.getPaymentMethod(),
                transaction.getCreatedAt(), transaction.getStaffId(),
                transaction.getBalanceBefore(), transaction.getBalanceAfter(), null, null, null, null);
    }

    private GuestCheckoutResponse registeredCustomerResponse(
            MerchantWalletTransaction transaction, Long merchantId, String currency) {
        Long customerWalletId = transaction.getReferenceId();
        CustomerWalletTransaction customerDebit = customerTransactionRepository
                .findByTransactionNumberAndReferenceType(transaction.getTransactionNumber(), CUSTOMER_GUEST_CHECKOUT)
                .orElseThrow(() -> new IllegalStateException("Paired customer transaction is missing"));
        CustomerWalletTransaction customerCredit = customerTransactionRepository
                .findByTransactionNumberAndReferenceType(
                        transaction.getTransactionNumber() + "-CREDIT", CUSTOMER_GUEST_CHECKOUT)
                .orElseThrow(() -> new IllegalStateException("Customer credit transaction is missing"));
        CustomerWalletAccount customerWallet = customerWalletRepository.findById(customerWalletId)
                .orElseThrow(() -> new IllegalStateException("Customer wallet was not created"));
        return new GuestCheckoutResponse(transaction.getTransactionNumber(), merchantId, false,
                transaction.getAmount(), currency, transaction.getStatus(), transaction.getPaymentMethod(),
                transaction.getCreatedAt(), transaction.getStaffId(),
                transaction.getBalanceBefore(), transaction.getBalanceAfter(),
                customerWallet.getCustomerId(), customerWalletId,
                customerCredit.getBalanceBefore(), customerDebit.getBalanceAfter());
    }

    private static BigDecimal normalizedAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 4 || amount.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Amount must be positive and fit numeric(19,4)");
        }
        return amount.setScale(4);
    }

    private static String normalizeDescription(String value, boolean registeredCustomer) {
        if (value == null || value.isBlank()) {
            return registeredCustomer ? "Registered customer checkout" : "Guest checkout";
        }
        return value.strip();
    }

    private static BigDecimal checkedBalance(BigDecimal current, BigDecimal amount) {
        BigDecimal result = current.add(amount);
        if (result.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessValidationException("Wallet balance exceeds numeric(19,4)");
        }
        return result;
    }
}
