package com.merchantplatform.customer.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.merchantplatform.customer.entity.Customer;
import com.merchantplatform.customer.entity.CustomerFamily;
import com.merchantplatform.customer.repository.CustomerFamilyRepository;
import com.merchantplatform.customer.repository.CustomerRepository;
import com.merchantplatform.qr.service.QrCodeService;

/**
 * Customer profile ({@code customers}) operations needed by registration and profile updates.
 * Merchant association and customer management APIs arrive in Phase 4.
 */
@Service
public class CustomerProfileService {

    private static final int MAX_CODE_ATTEMPTS = 5;

    private final CustomerRepository repository;
    private final CustomerFamilyRepository familyRepository;
    private final CustomerCodeGenerator codeGenerator;
    private final QrCodeService qrCodeService;

    public CustomerProfileService(CustomerRepository repository, CustomerFamilyRepository familyRepository,
                                  CustomerCodeGenerator codeGenerator, QrCodeService qrCodeService) {
        this.repository = repository;
        this.familyRepository = familyRepository;
        this.codeGenerator = codeGenerator;
        this.qrCodeService = qrCodeService;
    }

    /**
     * Creates the customer profile in the caller's transaction. The unique constraint on
     * {@code customer_code} remains the final guard against a (very unlikely) concurrent duplicate.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Customer createForUser(Long userId, String name, String area, String pincode, String dob, String gender) {
        Customer customer = repository.saveAndFlush(
                Customer.create(userId, name, uniqueCode(), area, pincode, dob, gender));
        familyRepository.save(CustomerFamily.createForOwner(name, userId));
        qrCodeService.createForCustomer(customer);
        return customer;
    }

    /** Keeps {@code customers.name} in step with the identity profile (the display name merchants see). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void syncName(Long userId, String name) {
        repository.findByUserId(userId).ifPresent(customer -> customer.setName(name));
    }

    @Transactional(readOnly = true)
    public Optional<String> findCustomerCode(Long userId) {
        return repository.findByUserId(userId).map(Customer::getCustomerCode);
    }

    private String uniqueCode() {
        for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
            String code = codeGenerator.next();
            if (!repository.existsByCustomerCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not generate a unique customer code");
    }
}
