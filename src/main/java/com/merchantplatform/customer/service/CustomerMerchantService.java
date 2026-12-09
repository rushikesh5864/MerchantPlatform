package com.merchantplatform.customer.service;

import java.util.List;

import com.merchantplatform.customer.dto.CustomerFamilyMerchantWalletDetails;
import com.merchantplatform.customer.repository.CustomerFamilyRepository;
import com.merchantplatform.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.common.exception.ResourceNotFoundException;
import com.merchantplatform.customer.dto.CustomerMerchantResponse;
import com.merchantplatform.customer.repository.CustomerRepository;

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
        if (!customerRepository.existsByUserId(customerId)) {
            throw new ResourceNotFoundException("Customer not found");
        }
        return customerRepository.findMerchantAccountsByCustomerId(customerId);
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
