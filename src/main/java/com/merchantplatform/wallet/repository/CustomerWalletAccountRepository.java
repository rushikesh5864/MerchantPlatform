package com.merchantplatform.wallet.repository;

import java.util.List;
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

    List<CustomerWalletAccount> findByIdInAndCustomerIdAndStatus(
            List<Long> ids, Long customerId, String status);

    @Query(value = """
            SELECT wallet.id AS "walletAccountId",
                   merchant.id AS "merchantId",
                   merchant.merchant_code AS "merchantCode",
                   merchant.business_name AS "businessName",
                   wallet.account_type AS "accountType",
                   wallet.balance AS "balance",
                   wallet.currency AS "currency"
              FROM app.customer_families family
              JOIN app.customer_wallet_accounts wallet
                ON wallet.customer_id = family.owner_user_id
              JOIN app.merchants merchant ON merchant.id = wallet.merchant_id
             WHERE family.id = :familyId
               AND family.owner_user_id = :ownerUserId
               AND family.status = 'ACTIVE'
               AND wallet.status = 'ACTIVE'
             ORDER BY merchant.business_name, wallet.id
            """, nativeQuery = true)
    List<FamilyWalletOptionProjection> findOwnerWalletOptions(
            @Param("familyId") Long familyId, @Param("ownerUserId") Long ownerUserId);
}
