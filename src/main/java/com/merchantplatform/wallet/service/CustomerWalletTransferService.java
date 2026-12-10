package com.merchantplatform.wallet.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.common.exception.InvalidTransactionException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.dto.CustomerWalletTransferRequest;
import com.merchantplatform.customer.dto.CustomerWalletTransferResponse;
import com.merchantplatform.customer.repository.CustomerFamilyMemberRepository;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.customer.service.CustomerWalletTransaction;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.enums.MerchantStatus;
import com.merchantplatform.merchant.enums.StaffStatus;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.merchant.repository.MerchantStaffRepository;
import com.merchantplatform.merchant.service.MerchantWalletTransaction;
import com.merchantplatform.wallet.entity.CustomerMerchantCustomer;
import com.merchantplatform.wallet.entity.CustomerWalletAccount;
import com.merchantplatform.wallet.entity.MerchantWallet;
import com.merchantplatform.wallet.repository.CustomerMerchantCustomerRepository;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;
import com.merchantplatform.wallet.repository.CustomerWalletTransactionRepository;
import com.merchantplatform.wallet.repository.MerchantWalletRepository;
import com.merchantplatform.wallet.repository.MerchantWalletTransactionRepository;

@Slf4j
@Service
public class CustomerWalletTransferService {

    private static final BigDecimal MAX_BALANCE = new BigDecimal("999999999999999.9999");
    private static final String TRANSFER_REFERENCE = "CUSTOMER_MERCHANT_TRANSFER";

    private final IdentityUserRepository identityUserRepository;
    private final CustomerRepository customerRepository;
    private final CustomerFamilyMemberRepository familyMemberRepository;
    private final MerchantRepository merchantRepository;
    private final MerchantStaffRepository merchantStaffRepository;
    private final CustomerMerchantCustomerRepository relationshipRepository;
    private final CustomerWalletAccountRepository customerWalletRepository;
    private final MerchantWalletRepository merchantWalletRepository;
    private final CustomerWalletTransactionRepository customerTransactionRepository;
    private final MerchantWalletTransactionRepository merchantTransactionRepository;

    public CustomerWalletTransferService(IdentityUserRepository identityUserRepository,
                                         CustomerRepository customerRepository,
                                         CustomerFamilyMemberRepository familyMemberRepository,
                                         MerchantRepository merchantRepository,
                                         MerchantStaffRepository merchantStaffRepository,
                                         CustomerMerchantCustomerRepository relationshipRepository,
                                         CustomerWalletAccountRepository customerWalletRepository,
                                         MerchantWalletRepository merchantWalletRepository,
                                         CustomerWalletTransactionRepository customerTransactionRepository,
                                         MerchantWalletTransactionRepository merchantTransactionRepository) {
        this.identityUserRepository = identityUserRepository;
        this.customerRepository = customerRepository;
        this.familyMemberRepository = familyMemberRepository;
        this.merchantRepository = merchantRepository;
        this.merchantStaffRepository = merchantStaffRepository;
        this.relationshipRepository = relationshipRepository;
        this.customerWalletRepository = customerWalletRepository;
        this.merchantWalletRepository = merchantWalletRepository;
        this.customerTransactionRepository = customerTransactionRepository;
        this.merchantTransactionRepository = merchantTransactionRepository;
    }

    @Transactional
    public CustomerWalletTransferResponse transfer(Long customerUserId, Long merchantId, UUID idempotencyKey,
                                                   CustomerWalletTransferRequest request) {
        IdentityUser customerUser = identityUserRepository.findByIdForUpdate(customerUserId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        customerRepository.findByUserId(customerUser.getId())
                .filter(profile -> profile.getStatus() == RecordStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        BigDecimal amount = normalizedAmount(request.amount());

        var existingTransaction = customerTransactionRepository
                .findByPerformedByUserIdAndIdempotencyKey(customerUser.getId(), idempotencyKey);
        if (existingTransaction.isPresent()) {
            return replay(existingTransaction.get(), customerUser.getId(), merchantId,
                    request.walletAccountId(), request.currency(), amount, request.staffId());
        }

        Merchant merchant = merchantRepository.findByIdForUpdate(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant not found"));
        if (merchant.getStatus() != MerchantStatus.ACTIVE) {
            throw new InvalidTransactionException("Merchant is not active");
        }
        validateStaff(merchantId, request.staffId());

        CustomerWalletAccount customerWallet = requirePayableWallet(
                customerUser.getId(), merchantId, request.walletAccountId());
        CustomerMerchantCustomer relationship = relationshipRepository
                .findForUpdate(merchantId, customerWallet.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"));
        if (!"ACTIVE".equals(relationship.getStatus())) {
            throw new InvalidTransactionException("Customer is not active for this merchant");
        }
        MerchantWallet merchantWallet = merchantWalletRepository.findByMerchantIdForUpdate(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant wallet not found"));
        if (!"ACTIVE".equals(merchantWallet.getStatus())) {
            throw new InvalidTransactionException("Merchant wallet is not active");
        }
        if (!request.currency().equals(customerWallet.getCurrency())
                || !request.currency().equals(merchantWallet.getCurrency())) {
            throw new InvalidTransactionException("Requested currency does not match the wallet currency");
        }

        BigDecimal customerBefore = customerWallet.getBalance();
        if (customerBefore.compareTo(amount) < 0) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT, "Insufficient wallet balance");
        }
        BigDecimal merchantBefore = merchantWallet.getWalletBalance();
        BigDecimal customerAfter = customerBefore.subtract(amount);
        if (merchantBefore.compareTo(amount) < 0) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT, "Insufficient merchant wallet balance");
        }
        BigDecimal merchantAfter = merchantBefore.subtract(amount);
        checkedBalance(merchantWallet.getTotalSales(), amount);
        customerWallet.debit(amount);
        merchantWallet.recordCustomerSale(amount);

        String transactionNumber = WalletTransactionNumberGenerator.generate(
                merchantId, customerWallet.getCustomerId());
        CustomerWalletTransaction customerTransaction = customerTransactionRepository.save(
                CustomerWalletTransaction.debit(customerWallet.getId(),
                        transactionNumber, amount, customerBefore, customerAfter, customerUserId,
                        merchantId, request.staffId(), idempotencyKey));
        MerchantWalletTransaction merchantTransaction = merchantTransactionRepository.save(
                MerchantWalletTransaction.customerTransferCredit(merchantWallet.getId(), transactionNumber, amount,
                        merchantBefore, merchantAfter, customerUserId, customerWallet.getId(),
                        request.staffId(), idempotencyKey));

        customerWalletRepository.flush();
        merchantWalletRepository.flush();
        customerTransactionRepository.flush();
        merchantTransactionRepository.flush();

        log.info("Customer wallet transfer {} from user {} to merchant {}",
                transactionNumber, customerUserId, merchantId);
        return response(transactionNumber, merchantId, customerWallet.getId(), customerWallet.getCustomerId(),
                customerUserId, amount, customerWallet.getCurrency(), customerTransaction.getStatus(),
                customerBefore, customerAfter, merchantBefore, merchantAfter,
                merchantTransaction.getPaymentMethod(), customerTransaction.getCreatedAt(),
                request.staffId());
    }

    @Transactional(readOnly = true)
    public CustomerWalletTransferResponse getTransfer(Long customerUserId, String transactionNumber) {
        CustomerWalletTransaction customerTransaction = customerTransactionRepository
                .findByTransactionNumberAndPerformedByUserId(transactionNumber, customerUserId)
                .filter(transaction -> TRANSFER_REFERENCE.equals(transaction.getReferenceType()))
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));
        MerchantWalletTransaction merchantTransaction = merchantTransactionRepository
                .findByTransactionNumber(transactionNumber)
                .orElseThrow(() -> new IllegalStateException("Paired merchant transaction is missing"));
        CustomerWalletAccount customerWallet = customerWalletRepository
                .findById(customerTransaction.getMerchantAccountId())
                .orElseThrow(() -> new IllegalStateException("Customer wallet for transfer is missing"));
        requireMatchingStatus(customerTransaction.getStatus(), merchantTransaction.getStatus());
        return response(transactionNumber, customerWallet.getMerchantId(), customerWallet.getId(),
                customerWallet.getCustomerId(), customerUserId,
                customerTransaction.getAmount(), customerWallet.getCurrency(), customerTransaction.getStatus(),
                customerTransaction.getBalanceBefore(), customerTransaction.getBalanceAfter(),
                merchantTransaction.getBalanceBefore(), merchantTransaction.getBalanceAfter(),
                merchantTransaction.getPaymentMethod(), customerTransaction.getCreatedAt(),
                merchantTransaction.getStaffId());
    }

    private CustomerWalletTransferResponse replay(CustomerWalletTransaction existing, Long performedByUserId,
                                                  Long merchantId, Long requestedWalletAccountId,
                                                  String currency, BigDecimal amount, Long requestedStaffId) {
        CustomerWalletAccount customerWallet = customerWalletRepository
                .findById(existing.getMerchantAccountId())
                .orElseThrow(() -> new IllegalStateException("Customer wallet for transfer is missing"));
        if (!TRANSFER_REFERENCE.equals(existing.getReferenceType())
                || !merchantId.equals(customerWallet.getMerchantId())
                || (requestedWalletAccountId != null
                        ? !requestedWalletAccountId.equals(customerWallet.getId())
                        : !performedByUserId.equals(customerWallet.getCustomerId()))
                || amount.compareTo(existing.getAmount()) != 0
                || !currency.equals(customerWallet.getCurrency())
                || !java.util.Objects.equals(requestedStaffId, existing.getStaffId())) {
            throw new InvalidTransactionException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different transfer");
        }
        MerchantWalletTransaction merchantTransaction = merchantTransactionRepository
                .findByTransactionNumber(existing.getTransactionNumber())
                .orElseThrow(() -> new IllegalStateException("Paired merchant transaction is missing"));
        if (!existing.getIdempotencyKey().equals(merchantTransaction.getIdempotencyKey())) {
            throw new IllegalStateException("Customer and merchant transfer idempotency keys do not match");
        }
        if (!java.util.Objects.equals(existing.getStaffId(), merchantTransaction.getStaffId())) {
            throw new IllegalStateException("Customer and merchant transfer staff attribution does not match");
        }
        requireMatchingStatus(existing.getStatus(), merchantTransaction.getStatus());
        return response(existing.getTransactionNumber(), merchantId, customerWallet.getId(),
                customerWallet.getCustomerId(), performedByUserId, existing.getAmount(), customerWallet.getCurrency(),
                existing.getStatus(), existing.getBalanceBefore(), existing.getBalanceAfter(),
                merchantTransaction.getBalanceBefore(), merchantTransaction.getBalanceAfter(),
                merchantTransaction.getPaymentMethod(), existing.getCreatedAt(), merchantTransaction.getStaffId());
    }

    private static CustomerWalletTransferResponse response(String transactionNumber, Long merchantId,
                                                           Long customerWalletId, Long walletOwnerUserId,
                                                           Long performedByUserId, BigDecimal amount, String currency,
                                                           String status, BigDecimal customerBefore,
                                                           BigDecimal customerAfter,
                                                           BigDecimal merchantBefore, BigDecimal merchantAfter,
                                                           String paymentMethod, Instant createdAt, Long staffId) {
        return new CustomerWalletTransferResponse(transactionNumber, merchantId, customerWalletId,
                walletOwnerUserId, performedByUserId, amount, currency,
                "DEBIT", "CREDIT", status, customerBefore, customerAfter, merchantBefore, merchantAfter,
                paymentMethod, createdAt, staffId);
    }

    private void validateStaff(Long merchantId, Long staffId) {
        if (staffId == null) {
            return;
        }
        var staff = merchantStaffRepository.findByIdAndMerchantIdAndStatusForUpdate(
                        staffId, merchantId, StaffStatus.ACTIVE)
                .filter(member -> "MERCHANT_MANAGER".equals(member.getRole())
                        || "MERCHANT_CASHIER".equals(member.getRole()))
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));
        identityUserRepository.findById(staff.getUserId())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));
    }

    private CustomerWalletAccount requirePayableWallet(
            Long performedByUserId, Long merchantId, Long requestedWalletAccountId) {
        CustomerWalletAccount wallet = requestedWalletAccountId == null
                ? customerWalletRepository.findForUpdate(merchantId, performedByUserId)
                        .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"))
                : customerWalletRepository.findByIdForUpdate(requestedWalletAccountId)
                        .filter(existing -> merchantId.equals(existing.getMerchantId()))
                        .orElseThrow(() -> new ResourceNotFoundException("Customer wallet not found"));
        if (!"ACTIVE".equals(wallet.getStatus())) {
            throw new InvalidTransactionException("Customer wallet is not active");
        }
        if (!performedByUserId.equals(wallet.getCustomerId())
                && familyMemberRepository.findActiveWalletGrantForUpdate(
                        performedByUserId, wallet.getId(), merchantId).isEmpty()) {
            throw new ResourceNotFoundException("Customer wallet not found");
        }
        return wallet;
    }

    private static void requireMatchingStatus(String customerStatus, String merchantStatus) {
        if (!customerStatus.equals(merchantStatus)) {
            throw new IllegalStateException("Paired wallet transaction statuses do not match");
        }
    }

    private static BigDecimal normalizedAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 4 || amount.compareTo(MAX_BALANCE) > 0) {
            throw new InvalidTransactionException("Amount must be positive and fit numeric(19,4)");
        }
        return amount.setScale(4);
    }

    private static BigDecimal checkedBalance(BigDecimal current, BigDecimal amount) {
        BigDecimal result = current.add(amount);
        if (result.compareTo(MAX_BALANCE) > 0) {
            throw new InvalidTransactionException("Merchant wallet balance exceeds numeric(19,4)");
        }
        return result;
    }
}
