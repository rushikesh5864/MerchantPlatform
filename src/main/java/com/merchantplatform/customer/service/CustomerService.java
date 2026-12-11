package com.merchantplatform.customer.service;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.customer.dto.CustomerSearchResponse;
import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.merchant.dto.MerchantOfferResponse;
import com.merchantplatform.merchant.entity.MerchantOffer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;
import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public Page<CustomerSearchResponse> searchCustomers(String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Object[]> results =
                customerRepository.searchCustomers(search, pageable);

        return results.map(row -> new CustomerSearchResponse(
                (String) row[0],
                (String) row[1],
                (String) row[2],
//                        row[3] != null
//                                ? ((Date) row[3]).toLocalDate()
//                                : null,
                (String) row[3],
                (String) row[4],
                (String) row[5],
                (Long) row[6]
        ));
    }


    public Customer inactiveCustomer(Long userId) {
       Customer customer = customerRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Customer not found for userId: " + userId));

        customer.setStatus(RecordStatus.INACTIVE);
        customer.setUpdatedAt(Instant.now());

        return customerRepository.save(customer);
    }

}