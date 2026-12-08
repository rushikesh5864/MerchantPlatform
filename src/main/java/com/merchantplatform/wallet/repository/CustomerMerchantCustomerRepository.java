package com.merchantplatform.wallet.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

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
}
