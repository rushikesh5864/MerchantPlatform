package com.merchantplatform.customer.repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.customer.entity.CustomerFamilyMember;

public interface CustomerFamilyMemberRepository extends JpaRepository<CustomerFamilyMember, Long> {

    Optional<CustomerFamilyMember> findByIdAndCustomerFamilyId(Long id, Long customerFamilyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select member from CustomerFamilyMember member
             where member.id = :memberId and member.customerFamilyId = :familyId
            """)
    Optional<CustomerFamilyMember> findByIdAndCustomerFamilyIdForUpdate(
            @Param("memberId") Long memberId, @Param("familyId") Long familyId);

    Optional<CustomerFamilyMember> findByCustomerFamilyIdAndUserId(Long customerFamilyId, Long userId);

    List<CustomerFamilyMember> findByCustomerFamilyIdAndStatusOrderByIdAsc(
            Long customerFamilyId, String status);

    List<CustomerFamilyMember> findByUserIdAndStatusOrderByIdAsc(Long userId, String status);

    @Query(value = """
            select distinct merchant.business_name
              from app.customer_family_members member
              join app.customer_families family
                on family.id = member.customer_family_id
               and family.status = 'ACTIVE'
              join app.customer_family_member_wallet_permissions permission
                on permission.family_member_id = member.id
              join app.customer_wallet_accounts wallet
                on wallet.id = permission.wallet_account_id
               and wallet.customer_id = family.owner_user_id
               and wallet.status = 'ACTIVE'
              join app.merchants merchant on merchant.id = wallet.merchant_id
             where member.id = :familyMemberId
               and member.status = 'ACTIVE'
             order by merchant.business_name
            """, nativeQuery = true)
    List<String> findGrantedMerchantNamesByFamilyMemberId(
            @Param("familyMemberId") Long familyMemberId);

    @Query(value = """
            select member.id
              from app.customer_family_members member
              join app.customer_families family
                on family.id = member.customer_family_id
              join app.customer_family_member_wallet_permissions permission
                on permission.family_member_id = member.id
              join app.customer_wallet_accounts wallet
                on wallet.id = permission.wallet_account_id
               and wallet.customer_id = family.owner_user_id
             where member.user_id = :userId
               and member.status = 'ACTIVE'
               and family.status = 'ACTIVE'
               and permission.wallet_account_id = :walletAccountId
               and wallet.merchant_id = :merchantId
             for update of member
            """, nativeQuery = true)
    Optional<Long> findActiveWalletGrantForUpdate(
            @Param("userId") Long userId,
            @Param("walletAccountId") Long walletAccountId,
            @Param("merchantId") Long merchantId);
}
