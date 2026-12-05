package com.merchantplatform.customer.service;

import com.merchantplatform.customer.dto.CustomerSearchResponse;
import com.merchantplatform.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerSearchResponse> searchCustomers(String search) {

        List<Object[]> results =
                customerRepository.searchCustomers(search);

        return results.stream()
                .map(row -> new CustomerSearchResponse(
                        (String) row[0],
                        (String) row[1],
                        (String) row[2],
//                        row[3] != null
//                                ? ((Date) row[3]).toLocalDate()
//                                : null,
                        (String) row[3],
                        (String) row[4],
                        (String) row[5]
                ))
                .toList();
    }
}