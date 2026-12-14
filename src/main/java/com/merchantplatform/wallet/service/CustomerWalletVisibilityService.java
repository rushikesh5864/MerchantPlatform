package com.merchantplatform.wallet.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.merchant.repository.MerchantRepository;
import com.merchantplatform.security.SecurityUtils;
import com.merchantplatform.wallet.dto.CustomerMerchantWalletResponse;
import com.merchantplatform.wallet.dto.CustomerWalletVisibilityResponse;
import com.merchantplatform.wallet.dto.AccessibleWalletResponse;
import com.merchantplatform.wallet.dto.MyWalletsResponse;
import com.merchantplatform.wallet.repository.CustomerWalletAccountRepository;
import com.merchantplatform.wallet.repository.CustomerWalletVisibilityRow;

@Service
public class CustomerWalletVisibilityService {

    private final CustomerRepository customerRepository;
    private final MerchantRepository merchantRepository;
    private final CustomerWalletAccountRepository walletRepository;

    public CustomerWalletVisibilityService(
            CustomerRepository customerRepository,
            MerchantRepository merchantRepository,
            CustomerWalletAccountRepository walletRepository) {
        this.customerRepository = customerRepository;
        this.merchantRepository = merchantRepository;
        this.walletRepository = walletRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerWalletVisibilityResponse> getWalletsForCurrentCustomer() {
        Long customerUserId = SecurityUtils.currentUserId();
        if (!customerRepository.existsByUserId(customerUserId)) {
            throw new ResourceNotFoundException("Customer not found");
        }

        return walletRepository.findWalletVisibilityByCustomerUserId(customerUserId, null)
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

    @Transactional(readOnly = true)
    public MyWalletsResponse getMyWallets() {
        Long customerUserId = SecurityUtils.currentUserId();
        if (!customerRepository.existsByUserId(customerUserId)) {
            throw new ResourceNotFoundException("Customer not found");
        }

        List<CustomerWalletVisibilityRow> walletRows =
                walletRepository.findWalletVisibilityByCustomerUserId(customerUserId, null);
        List<AccessibleWalletResponse> individualWallets = walletRows.stream()
                .filter(row -> "INDIVIDUAL".equals(row.getWalletView()))
                .map(row -> toAccessibleWallet(row, "OWN", null))
                .toList();
        List<AccessibleWalletResponse> familyWallets = walletRows.stream()
                .filter(row -> "MEMBER_FAMILY".equals(row.getWalletView()))
                .filter(row -> !customerUserId.equals(row.getFamilyOwnerUserId()))
                .map(row -> toAccessibleWallet(row, "FAMILY", row.getFamilyName()))
                .toList();

        return new MyWalletsResponse(individualWallets, familyWallets);
    }

    @Transactional(readOnly = true)
    public List<CustomerMerchantWalletResponse> getWalletsForCurrentCustomerAndMerchant(Long merchantId) {
        Long customerUserId = SecurityUtils.currentUserId();
        if (!customerRepository.existsByUserId(customerUserId)) {
            throw new ResourceNotFoundException("Customer not found");
        }
        if (!merchantRepository.existsById(merchantId)) {
            throw new ResourceNotFoundException("Merchant not found");
        }

        return walletRepository.findWalletVisibilityByCustomerUserId(customerUserId, merchantId)
                .stream()
                .filter(row -> !"OWN_FAMILY".equals(row.getWalletView()))
                .map(row -> new CustomerMerchantWalletResponse(
                        "INDIVIDUAL".equals(row.getWalletView()) ? "INDIVIDUAL" : "FAMILY",
                        row.getCustomerFamilyId(),
                        row.getFamilyName(),
                        row.getFamilyOwnerUserId(),
                        row.getWalletAccountId(),
                        row.getWalletOwnerUserId(),
                        row.getWalletOwnerName(),
                        row.getMerchantId(),
                        row.getMerchantCode(),
                        row.getBusinessName(),
                        row.getAccountType(),
                        row.getBalance(),
                        row.getCurrency()))
                .toList();
    }

    private static AccessibleWalletResponse toAccessibleWallet(
            CustomerWalletVisibilityRow row, String walletType, String familyName) {
        return new AccessibleWalletResponse(
                row.getWalletOwnerUserId(),
                row.getWalletOwnerName(),
                familyName,
                row.getBusinessName(),
                row.getBalance(),
                row.getCurrency(),
                walletType);
    }
}
