package com.merchantplatform.customer.repository;

import java.util.List;
import java.util.Optional;

import com.merchantplatform.customer.dto.CustomerMerchantResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.customer.entity.Customer;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByUserId(Long userId);

    boolean existsByCustomerCode(String customerCode);

    @Query(value = """
        SELECT m.merchant_code AS "merchantCode",
               m.business_name AS "businessName",
               m.mobile_number AS "mobileNo",
               m.business_description AS "businessDescription",
               m.status AS "status",
               cwa.balance AS "balance",
               cwa.account_type AS "accountType",
               cwa.id AS "walletAccountId",
               m.id AS "merchantId"
        FROM app.customers c
        JOIN app.customer_wallet_accounts cwa ON cwa.customer_id = c.user_id
        JOIN app.merchants m ON m.id = cwa.merchant_id
        WHERE c.user_id = :customerId
        ORDER BY m.business_name, cwa.id
        """, nativeQuery = true)
    List<CustomerMerchantResponse> findMerchantAccountsByCustomerId(
            @Param("customerId") Long customerId);

    @Query(value = """
        SELECT
            c.name AS name,
            c.customer_code AS customerCode,
            c.gender AS gender,
            c.dob AS dob,
            c.status AS status,
            u.mobile_number AS mobileNumber,
            c.user_id AS userId
        FROM app.customers c
        JOIN app.identity_users u ON c.user_id = u.id
        WHERE
            LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
            OR u.mobile_number LIKE CONCAT('%', :search, '%')
        """,
        countQuery = """
                SELECT COUNT(*) FROM app.customers c
                JOIN app.identity_users u ON c.user_id = u.id
                WHERE
                    LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR u.mobile_number LIKE CONCAT('%', :search, '%')
            """,
            nativeQuery = true)
    Page<Object[]> searchCustomers(@Param("search") String search, Pageable pageable);

    boolean existsByUserId(Long customerId);
}
