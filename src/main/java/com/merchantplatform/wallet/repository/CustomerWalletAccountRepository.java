package com.merchantplatform.wallet.repository;

import java.util.Optional;
import java.util.List;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select wallet from CustomerWalletAccount wallet where wallet.id = :walletAccountId")
    Optional<CustomerWalletAccount> findByIdForUpdate(@Param("walletAccountId") Long walletAccountId);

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

    @Query(value = """
            SELECT wallet_view AS "walletView",
                   customer_family_id AS "customerFamilyId",
                   family_name AS "familyName",
                   family_owner_user_id AS "familyOwnerUserId",
                   wallet_account_id AS "walletAccountId",
                   wallet_owner_user_id AS "walletOwnerUserId",
                   merchant_id AS "merchantId",
                   merchant_code AS "merchantCode",
                   business_name AS "businessName",
                   account_type AS "accountType",
                   balance AS "balance",
                   currency AS "currency",
                   NULLIF(TRIM(CONCAT_WS(' ', wallet_owner.first_name, wallet_owner.last_name)), '')
                       AS "walletOwnerName"
              FROM (
                    SELECT 'INDIVIDUAL'::varchar AS wallet_view,
                           NULL::bigint AS customer_family_id,
                           NULL::varchar AS family_name,
                           NULL::bigint AS family_owner_user_id,
                           wallet.id AS wallet_account_id,
                           wallet.customer_id AS wallet_owner_user_id,
                           merchant.id AS merchant_id,
                           merchant.merchant_code AS merchant_code,
                           merchant.business_name AS business_name,
                           wallet.account_type AS account_type,
                           wallet.balance AS balance,
                           wallet.currency AS currency
                      FROM app.customer_wallet_accounts wallet
                      JOIN app.merchants merchant ON merchant.id = wallet.merchant_id
                     WHERE wallet.customer_id = :customerUserId
                       AND wallet.status = 'ACTIVE'
                       AND (CAST(:merchantId AS bigint) IS NULL
                            OR wallet.merchant_id = CAST(:merchantId AS bigint))
                    UNION ALL
                    SELECT 'OWN_FAMILY'::varchar,
                           family.id,
                           family.name,
                           family.owner_user_id,
                           wallet.id,
                           wallet.customer_id,
                           merchant.id,
                           merchant.merchant_code,
                           merchant.business_name,
                           wallet.account_type,
                           wallet.balance,
                           wallet.currency
                      FROM app.customer_families family
                      JOIN app.customer_wallet_accounts wallet
                        ON wallet.customer_id = family.owner_user_id
                      JOIN app.merchants merchant ON merchant.id = wallet.merchant_id
                     WHERE family.owner_user_id = :customerUserId
                       AND family.status = 'ACTIVE'
                       AND wallet.status = 'ACTIVE'
                       AND (CAST(:merchantId AS bigint) IS NULL
                            OR wallet.merchant_id = CAST(:merchantId AS bigint))
                    UNION ALL
                    SELECT 'MEMBER_FAMILY'::varchar,
                           family.id,
                           family.name,
                           family.owner_user_id,
                           wallet.id,
                           wallet.customer_id,
                           merchant.id,
                           merchant.merchant_code,
                           merchant.business_name,
                           wallet.account_type,
                           wallet.balance,
                           wallet.currency
                      FROM app.customer_family_members family_member
                      JOIN app.customer_families family
                        ON family.id = family_member.customer_family_id
                      JOIN app.customer_wallet_accounts wallet
                        ON wallet.customer_id = family.owner_user_id
                      JOIN app.customer_family_member_wallet_permissions permission
                        ON permission.family_member_id = family_member.id
                       AND permission.wallet_account_id = wallet.id
                      JOIN app.merchants merchant ON merchant.id = wallet.merchant_id
                     WHERE family_member.user_id = :customerUserId
                       AND family_member.status = 'ACTIVE'
                       AND family.status = 'ACTIVE'
                       AND wallet.status = 'ACTIVE'
                       AND (CAST(:merchantId AS bigint) IS NULL
                            OR wallet.merchant_id = CAST(:merchantId AS bigint))
                   ) wallet_views
              JOIN app.identity_users wallet_owner ON wallet_owner.id = wallet_views.wallet_owner_user_id
             ORDER BY wallet_view, customer_family_id NULLS FIRST, business_name, wallet_account_id
            """, nativeQuery = true)
    List<CustomerWalletVisibilityRow> findWalletVisibilityByCustomerUserId(
            @Param("customerUserId") Long customerUserId,
            @Param("merchantId") Long merchantId);
}
