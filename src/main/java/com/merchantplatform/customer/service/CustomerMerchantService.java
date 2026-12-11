package com.merchantplatform.customer.service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.common.exception.UnauthorizedAccessException;
import com.merchantplatform.customer.dto.CustomerFamilyMerchantWalletDetails;
import com.merchantplatform.customer.dto.CustomerMerchantResponse;
import com.merchantplatform.customer.repository.CustomerFamilyRepository;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerMerchantService {

    private final CustomerRepository customerRepository;

    private final CustomerFamilyRepository customerFamilyRepository;

    public CustomerMerchantService(CustomerRepository customerRepository, CustomerFamilyRepository customerFamilyRepository) {
        this.customerRepository = customerRepository;
        this.customerFamilyRepository = customerFamilyRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerMerchantResponse> getMerchants(Long customerId) {
        if (!SecurityUtils.currentUserId().equals(customerId)) {
            throw new UnauthorizedAccessException("You can only view your own merchant wallets");
        }
        if (!customerRepository.existsByUserId(customerId)) {
            throw new ResourceNotFoundException("Customer not found");
        }

        Map<Long, CustomerMerchantResponse> merchantsById = new LinkedHashMap<>();
        customerRepository.findMerchantAccountsByCustomerId(customerId)
                .forEach(merchant -> merchantsById.putIfAbsent(merchant.getMerchantId(), merchant));
        customerFamilyRepository.findGrantedFamilyMerchantAccountsByCustomerId(customerId)
                .forEach(merchant -> merchantsById.putIfAbsent(merchant.getMerchantId(), merchant));
        return merchantsById.values().stream()
                .sorted(Comparator.comparing(CustomerMerchantResponse::getBusinessName)
                        .thenComparing(CustomerMerchantResponse::getMerchantId))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerFamilyMerchantWalletDetails> getWalletAccountsDetails(Long customerFamilyId) {
        if (!customerFamilyRepository.existsById(customerFamilyId)) {
            throw new ResourceNotFoundException("Customer family not found");
        }
        return customerFamilyRepository.findWalletAccountsDetailsByCustomerFamilyId(
                customerFamilyId, SecurityUtils.currentUserId());
    }
}
