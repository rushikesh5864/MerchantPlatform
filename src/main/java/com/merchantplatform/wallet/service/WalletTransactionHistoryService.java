package com.merchantplatform.wallet.service;

import java.time.Instant;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.common.exception.BusinessValidationException;
import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.common.response.PageResponse;
import com.merchantplatform.customer.dto.CustomerWalletTransactionHistoryResponse;
import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.identity.entity.IdentityUser;
import com.merchantplatform.identity.enums.UserStatus;
import com.merchantplatform.identity.repository.IdentityUserRepository;
import com.merchantplatform.merchant.dto.MerchantWalletTransactionHistoryResponse;
import com.merchantplatform.merchant.service.MerchantAccessService;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.repository.CustomerWalletTransactionRepository;
import com.merchantplatform.wallet.repository.MerchantWalletTransactionRepository;

@Service
public class WalletTransactionHistoryService {

    private static final String CUSTOMER_VIEW = "CUSTOMER_VIEW";

    private final IdentityUserRepository identityUserRepository;
    private final CustomerRepository customerRepository;
    private final CustomerWalletTransactionRepository customerTransactionRepository;
    private final MerchantWalletTransactionRepository merchantTransactionRepository;
    private final MerchantAccessService merchantAccessService;

    public WalletTransactionHistoryService(IdentityUserRepository identityUserRepository,
                                           CustomerRepository customerRepository,
                                           CustomerWalletTransactionRepository customerTransactionRepository,
                                           MerchantWalletTransactionRepository merchantTransactionRepository,
                                           MerchantAccessService merchantAccessService) {
        this.identityUserRepository = identityUserRepository;
        this.customerRepository = customerRepository;
        this.customerTransactionRepository = customerTransactionRepository;
        this.merchantTransactionRepository = merchantTransactionRepository;
        this.merchantAccessService = merchantAccessService;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerWalletTransactionHistoryResponse> customerHistory(
            String transactionType, String status, Instant fromDate, Instant toDate, int page, int size) {
        return customerHistory(null, transactionType, status, fromDate, toDate, page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerWalletTransactionHistoryResponse> customerHistoryForMerchant(
            Long merchantId, String transactionType, String status, Instant fromDate, Instant toDate,
            int page, int size) {
        return customerHistory(merchantId, transactionType, status, fromDate, toDate, page, size);
    }

    private PageResponse<CustomerWalletTransactionHistoryResponse> customerHistory(
            Long merchantId, String transactionType, String status, Instant fromDate, Instant toDate,
            int page, int size) {
        Long customerUserId = SecurityUtils.currentUserId();
        IdentityUser customerUser = identityUserRepository.findById(customerUserId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Customer customer = customerRepository.findByUserId(customerUser.getId())
                .filter(profile -> profile.getStatus() == RecordStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        validateDateRange(fromDate, toDate);

        Page<CustomerWalletTransactionRepository.CustomerHistoryRow> transactions =
                customerTransactionRepository.findHistory(customer.getUserId(), merchantId, normalize(transactionType),
                        normalize(status), fromDate, toDate, PageRequest.of(page, size));
        return PageResponse.from(transactions, transaction -> new CustomerWalletTransactionHistoryResponse(
                transaction.getTransactionNumber(), historyTransactionType(
                        transaction.getTransactionType(), transaction.getReferenceType(),
                        transaction.getWalletOwnerUserId(), transaction.getPerformedByUserId()),
                transaction.getReferenceType(),
                transaction.getAmount(), transaction.getStatus(), transaction.getTransactionDate(),
                customerTransactionDescription(transaction, customerUserId), transaction.getTransactionReferenceNumber(),
                transaction.getCustomerWalletId(), transaction.getWalletOwnerUserId(),
                transaction.getMerchantId(), transaction.getMerchantName(), transaction.getPerformedByUserId(),
                transaction.getWalletOwnerName(), transaction.getPerformedByName(),
                transaction.getStaffId(), transaction.getStaffName()));
    }

    @Transactional(readOnly = true)
    public PageResponse<MerchantWalletTransactionHistoryResponse> merchantHistory(
            Long merchantId, String transactionType, String status, Instant fromDate, Instant toDate,
            int page, int size) {
//        merchantAccessService.requirePermission(merchantId, CUSTOMER_VIEW);
        validateDateRange(fromDate, toDate);

        Page<MerchantWalletTransactionRepository.MerchantHistoryRow> transactions =
                merchantTransactionRepository.findHistory(merchantId, null, normalize(transactionType),
                        normalize(status), fromDate, toDate, PageRequest.of(page, size));
        return PageResponse.from(transactions, transaction -> new MerchantWalletTransactionHistoryResponse(
                transaction.getTransactionNumber(), historyTransactionType(
                        transaction.getTransactionType(), transaction.getReferenceType(),
                        transaction.getWalletOwnerUserId(), transaction.getPerformedByUserId()),
                transaction.getReferenceType(),
                transaction.getAmount(), transaction.getStatus(), transaction.getTransactionDate(),
                merchantTransactionDescription(transaction), transaction.getTransactionReferenceNumber(),
                transaction.getPaymentMethod(), "GUEST_CHECKOUT".equals(transaction.getReferenceType()),
                transaction.getCustomerUserId(), transaction.getCustomerName(),
                transaction.getCustomerMobileNumber(), transaction.getWalletOwnerUserId(),
                transaction.getWalletOwnerName(), transaction.getPerformedByUserId(),
                transaction.getPerformedByName(), transaction.getStaffId(), transaction.getStaffName()));
    }

    @Transactional(readOnly = true)
    public PageResponse<MerchantWalletTransactionHistoryResponse> merchantCustomerHistory(
            Long merchantId, Long customerUserId, String transactionType, String status,
            Instant fromDate, Instant toDate, int page, int size) {
        validateDateRange(fromDate, toDate);

        Page<MerchantWalletTransactionRepository.MerchantHistoryRow> transactions =
                merchantTransactionRepository.findHistory(merchantId, customerUserId, normalize(transactionType),
                        normalize(status), fromDate, toDate, PageRequest.of(page, size));
        return PageResponse.from(transactions, transaction -> new MerchantWalletTransactionHistoryResponse(
                transaction.getTransactionNumber(), historyTransactionType(
                        transaction.getTransactionType(), transaction.getReferenceType(),
                        transaction.getWalletOwnerUserId(), transaction.getPerformedByUserId()),
                transaction.getReferenceType(),
                transaction.getAmount(), transaction.getStatus(), transaction.getTransactionDate(),
                merchantTransactionDescription(transaction), transaction.getTransactionReferenceNumber(),
                transaction.getPaymentMethod(), "GUEST_CHECKOUT".equals(transaction.getReferenceType()),
                transaction.getCustomerUserId(), transaction.getCustomerName(),
                transaction.getCustomerMobileNumber(), transaction.getWalletOwnerUserId(),
                transaction.getWalletOwnerName(), transaction.getPerformedByUserId(),
                transaction.getPerformedByName(), transaction.getStaffId(), transaction.getStaffName()));
    }

    private static String historyTransactionType(
            String transactionType, String referenceType, Long walletOwnerUserId, Long performedByUserId) {
        return "CUSTOMER_MERCHANT_TRANSFER".equals(referenceType)
                && walletOwnerUserId != null
                && !walletOwnerUserId.equals(performedByUserId)
                ? "PAYMENT"
                : transactionType;
    }

    private static String customerTransactionDescription(
            CustomerWalletTransactionRepository.CustomerHistoryRow transaction, Long viewerUserId) {
        if (!"CUSTOMER_MERCHANT_TRANSFER".equals(transaction.getReferenceType())
                || transaction.getWalletOwnerUserId().equals(transaction.getPerformedByUserId())
                || transaction.getWalletOwnerName() == null || transaction.getPerformedByName() == null) {
            return transaction.getDescription();
        }
        String amount = formatAmount(transaction.getAmount(), transaction.getCurrency());
        if (viewerUserId.equals(transaction.getPerformedByUserId())) {
            return "Payment of " + amount + " made using " + transaction.getWalletOwnerName() + "'s wallet";
        }
        return amount + " payment made by " + transaction.getPerformedByName() + " using your wallet";
    }

    private static String merchantTransactionDescription(
            MerchantWalletTransactionRepository.MerchantHistoryRow transaction) {
        if (!"CUSTOMER_MERCHANT_TRANSFER".equals(transaction.getReferenceType())
                || transaction.getWalletOwnerUserId() == null
                || transaction.getWalletOwnerUserId().equals(transaction.getPerformedByUserId())
                || transaction.getCustomerName() == null || transaction.getWalletOwnerName() == null) {
            return transaction.getDescription();
        }
        return "Payment made by " + transaction.getCustomerName() + " using "
                + transaction.getWalletOwnerName() + "'s family wallet";
    }

    private static String formatAmount(java.math.BigDecimal amount, String currency) {
        String amountValue = amount.stripTrailingZeros().toPlainString();
        return "INR".equals(currency) ? "\u20B9" + amountValue : currency + " " + amountValue;
    }

    private static void validateDateRange(Instant fromDate, Instant toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new BusinessValidationException("fromDate must be earlier than or equal to toDate");
        }
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.strip().toUpperCase(Locale.ROOT);
    }
}
