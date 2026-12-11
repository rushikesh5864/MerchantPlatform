package com.merchantplatform.customer.repository;

import java.util.List;
import java.util.Optional;

import com.merchantplatform.customer.dto.CustomerFamilyMerchantWalletDetails;
import com.merchantplatform.customer.dto.CustomerMerchantResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import com.merchantplatform.customer.entity.CustomerFamily;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerFamilyRepository extends JpaRepository<CustomerFamily, Long> {

    Optional<CustomerFamily> findByIdAndOwnerUserId(Long id, Long ownerUserId);

    Optional<CustomerFamily> findByOwnerUserId(Long ownerUserId);

    @Query(value = """
            SELECT family.id AS "customerFamilyId",
                   COALESCE(member.user_id, family.owner_user_id) AS "userId",
                   COALESCE(member.relationship, 'Owner') AS "relationship",
                   COALESCE(member.role, 'OWNER') AS "role",
                   wallet.id AS "walletAccountId",
                   wallet.customer_id AS "walletOwnerUserId",
                   wallet.balance AS "balance",
                   wallet.currency AS "currency",
                   merchant.id AS "merchantId",
                   merchant.merchant_code AS "merchantCode",
                   merchant.business_name AS "businessName",
                   merchant.mobile_number AS "mobileNo",
                   merchant.business_description AS "businessDescription",
                   merchant.status AS "status"
              FROM app.customer_families family
              JOIN app.customer_wallet_accounts wallet
                ON wallet.customer_id = family.owner_user_id
               AND wallet.status = 'ACTIVE'
              JOIN app.merchants merchant ON merchant.id = wallet.merchant_id
              LEFT JOIN app.customer_family_members member
                ON member.customer_family_id = family.id
               AND member.user_id = :viewerUserId
               AND member.status = 'ACTIVE'
              LEFT JOIN app.customer_family_member_wallet_permissions permission
                ON permission.family_member_id = member.id
               AND permission.wallet_account_id = wallet.id
             WHERE family.id = :customerFamilyId
               AND family.status = 'ACTIVE'
               AND (family.owner_user_id = :viewerUserId OR permission.id IS NOT NULL)
             ORDER BY merchant.business_name, wallet.id
            """, nativeQuery = true)
    List<CustomerFamilyMerchantWalletDetails> findWalletAccountsDetailsByCustomerFamilyId(
            @Param("customerFamilyId") Long customerFamilyId,
            @Param("viewerUserId") Long viewerUserId);

    @Query(value = """
            SELECT merchant.merchant_code AS "merchantCode",
                   merchant.business_name AS "businessName",
                   merchant.mobile_number AS "mobileNo",
                   merchant.business_description AS "businessDescription",
                   merchant.status AS "status",
                   wallet.balance AS "balance",
                   wallet.account_type AS "accountType",
                   wallet.id AS "walletAccountId",
                   merchant.id AS "merchantId"
              FROM app.customer_family_members family_member
              JOIN app.customer_families family
                ON family.id = family_member.customer_family_id
               AND family.status = 'ACTIVE'
              JOIN app.customer_family_member_wallet_permissions permission
                ON permission.family_member_id = family_member.id
              JOIN app.customer_wallet_accounts wallet
                ON wallet.id = permission.wallet_account_id
               AND wallet.customer_id = family.owner_user_id
               AND wallet.status = 'ACTIVE'
              JOIN app.merchants merchant ON merchant.id = wallet.merchant_id
             WHERE family_member.user_id = :customerId
               AND family_member.status = 'ACTIVE'
             ORDER BY merchant.business_name, merchant.id, wallet.id
            """, nativeQuery = true)
    List<CustomerMerchantResponse> findGrantedFamilyMerchantAccountsByCustomerId(
            @Param("customerId") Long customerId);

}