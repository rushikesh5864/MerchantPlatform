package com.merchantplatform.wallet.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.dto.CustomerWalletVisibilityResponse;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;

@Service
public class CustomerWalletVisibilityService {

    private final CustomerRepository customerRepository;
    private final CustomerWalletAccountRepository walletRepository;

    public CustomerWalletVisibilityService(
            CustomerRepository customerRepository,
            CustomerWalletAccountRepository walletRepository) {
        this.customerRepository = customerRepository;
        this.walletRepository = walletRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerWalletVisibilityResponse> getWalletsForCurrentCustomer() {
        Long customerUserId = SecurityUtils.currentUserId();
        if (!customerRepository.existsByUserId(customerUserId)) {
            throw new ResourceNotFoundException("Customer not found");
        }

        return walletRepository.findWalletVisibilityByCustomerUserId(customerUserId)
                .stream()
                .map(row -> new CustomerWalletVisibilityResponse(
                        row.getWalletView(),
                        row.getCustomerFamilyId(),
                        row.getFamilyName(),
                        row.getFamilyOwnerUserId(),
                        switch (row.getWalletView()) {
                            case "OWN_FAMILY" -> "OWNER";
                            case "MEMBER_FAMILY" -> "MEMBER";
                            default -> null;
                        },
                        row.getWalletAccountId(),
                        row.getWalletOwnerUserId(),
                        row.getMerchantId(),
                        row.getMerchantCode(),
                        row.getBusinessName(),
                        row.getAccountType(),
                        row.getBalance(),
                        row.getCurrency()))
                .toList();
    }
}
