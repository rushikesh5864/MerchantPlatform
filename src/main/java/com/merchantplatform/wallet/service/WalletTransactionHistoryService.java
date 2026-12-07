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
        Long customerUserId = SecurityUtils.currentUserId();
        IdentityUser customerUser = identityUserRepository.findById(customerUserId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        Customer customer = customerRepository.findByUserId(customerUser.getId())
                .filter(profile -> profile.getStatus() == RecordStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        validateDateRange(fromDate, toDate);

        Page<CustomerWalletTransactionRepository.CustomerHistoryRow> transactions =
                customerTransactionRepository.findHistory(customer.getUserId(), normalize(transactionType),
                        normalize(status), fromDate, toDate, PageRequest.of(page, size));
        return PageResponse.from(transactions, transaction -> new CustomerWalletTransactionHistoryResponse(
                transaction.getTransactionNumber(), transaction.getTransactionType(), transaction.getReferenceType(),
                transaction.getAmount(), transaction.getStatus(), transaction.getTransactionDate(),
                transaction.getDescription(), transaction.getTransactionReferenceNumber(),
                transaction.getMerchantId(), transaction.getMerchantName()));
    }

    @Transactional(readOnly = true)
    public PageResponse<MerchantWalletTransactionHistoryResponse> merchantHistory(
            Long merchantId, String transactionType, String status, Instant fromDate, Instant toDate,
            int page, int size) {
//        merchantAccessService.requirePermission(merchantId, CUSTOMER_VIEW);
        validateDateRange(fromDate, toDate);

        Page<MerchantWalletTransactionRepository.MerchantHistoryRow> transactions =
                merchantTransactionRepository.findHistory(merchantId, normalize(transactionType),
                        normalize(status), fromDate, toDate, PageRequest.of(page, size));
        return PageResponse.from(transactions, transaction -> new MerchantWalletTransactionHistoryResponse(
                transaction.getTransactionNumber(), transaction.getTransactionType(), transaction.getReferenceType(),
                transaction.getAmount(), transaction.getStatus(), transaction.getTransactionDate(),
                transaction.getDescription(), transaction.getTransactionReferenceNumber(),
                transaction.getPaymentMethod(), transaction.getCustomerUserId(), transaction.getCustomerName(),
                transaction.getCustomerMobileNumber()));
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
