package com.merchantplatform.wallet.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.wallet.entity.CustomerMerchantCustomer;

public interface CustomerMerchantCustomerRepository extends JpaRepository<CustomerMerchantCustomer, Long> {

    @Modifying
    @Query(value = """
            insert into customer_merchant_customers (merchant_id, user_id, status, joined_at)
            values (:merchantId, :customerUserId, 'ACTIVE', CURRENT_TIMESTAMP)
            on conflict (merchant_id, user_id) do nothing
            """, nativeQuery = true)
    int createIfAbsent(@Param("merchantId") Long merchantId, @Param("customerUserId") Long customerUserId);

    Optional<CustomerMerchantCustomer> findByMerchantIdAndUserId(Long merchantId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select relationship from CustomerMerchantCustomer relationship
             where relationship.merchantId = :merchantId and relationship.userId = :customerUserId
            """)
    Optional<CustomerMerchantCustomer> findForUpdate(@Param("merchantId") Long merchantId,
                                                     @Param("customerUserId") Long customerUserId);

    @Query(value = """
            SELECT customer.id AS "customerId",
                   customer.user_id AS "customerUserId",
                   customer.name AS "name",
                   identity_user.mobile_number AS "mobileNumber",
                   COALESCE(wallet.balance, 0) AS "walletBalance",
                   COALESCE(relationship.joined_at, relationship.created_at) AS "registrationDate"
            FROM app.customer_merchant_customers relationship
            JOIN app.customers customer ON customer.user_id = relationship.user_id
            JOIN app.identity_users identity_user ON identity_user.id = relationship.user_id
            LEFT JOIN app.customer_wallet_accounts wallet
                   ON wallet.customer_id = relationship.user_id
                  AND wallet.merchant_id = relationship.merchant_id
            WHERE relationship.merchant_id = :merchantId
            ORDER BY
                CASE WHEN :sortBy = 'name' AND :sortDirection = 'ASC' THEN customer.name END ASC,
                CASE WHEN :sortBy = 'name' AND :sortDirection = 'DESC' THEN customer.name END DESC,
                CASE WHEN :sortBy = 'mobileNumber' AND :sortDirection = 'ASC' THEN identity_user.mobile_number END ASC,
                CASE WHEN :sortBy = 'mobileNumber' AND :sortDirection = 'DESC' THEN identity_user.mobile_number END DESC,
                CASE WHEN :sortBy = 'walletBalance' AND :sortDirection = 'ASC' THEN COALESCE(wallet.balance, 0) END ASC,
                CASE WHEN :sortBy = 'walletBalance' AND :sortDirection = 'DESC' THEN COALESCE(wallet.balance, 0) END DESC,
                CASE WHEN :sortBy = 'registrationDate' AND :sortDirection = 'ASC'
                     THEN COALESCE(relationship.joined_at, relationship.created_at) END ASC,
                CASE WHEN :sortBy = 'registrationDate' AND :sortDirection = 'DESC'
                     THEN COALESCE(relationship.joined_at, relationship.created_at) END DESC,
                relationship.id DESC
            """,
            countQuery = """
            SELECT count(*)
            FROM app.customer_merchant_customers relationship
            JOIN app.customers customer ON customer.user_id = relationship.user_id
            JOIN app.identity_users identity_user ON identity_user.id = relationship.user_id
            WHERE relationship.merchant_id = :merchantId
            """,
            nativeQuery = true)
    Page<MerchantCustomerRow> findCustomersByMerchantId(@Param("merchantId") Long merchantId,
                                                         @Param("sortBy") String sortBy,
                                                         @Param("sortDirection") String sortDirection,
                                                         Pageable pageable);

    interface MerchantCustomerRow {

        Long getCustomerId();

        Long getCustomerUserId();

        String getName();

        String getMobileNumber();

        java.math.BigDecimal getWalletBalance();

        java.time.Instant getRegistrationDate();
    }
}
