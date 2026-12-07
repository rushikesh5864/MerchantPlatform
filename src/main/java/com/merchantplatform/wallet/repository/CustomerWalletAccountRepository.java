package com.merchantplatform.wallet.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.wallet.entity.CustomerWalletAccount;

public interface CustomerWalletAccountRepository extends JpaRepository<CustomerWalletAccount, Long> {

    @Modifying
    @Query(value = """
            insert into customer_wallet_accounts (customer_id, merchant_id)
            values (:customerUserId, :merchantId)
            on conflict (customer_id, merchant_id) do nothing
            """, nativeQuery = true)
    int createIfAbsent(@Param("merchantId") Long merchantId, @Param("customerUserId") Long customerUserId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select wallet from CustomerWalletAccount wallet
             where wallet.merchantId = :merchantId and wallet.customerId = :customerUserId
            """)
    Optional<CustomerWalletAccount> findForUpdate(@Param("merchantId") Long merchantId,
                                                  @Param("customerUserId") Long customerUserId);
}
