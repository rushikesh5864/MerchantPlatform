package com.merchantplatform.merchant.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.merchant.dto.MerchantMembershipView;
import com.merchantplatform.merchant.dto.StaffView;
import com.merchantplatform.merchant.entity.MerchantStaff;
import com.merchantplatform.merchant.enums.StaffStatus;

public interface MerchantStaffRepository extends JpaRepository<MerchantStaff, Long> {

    Optional<MerchantStaff> findByMerchantIdAndUserId(Long merchantId, Long userId);

    Optional<MerchantStaff> findByMerchantIdAndUserIdAndStatus(Long merchantId, Long userId, StaffStatus status);

    Optional<MerchantStaff> findByIdAndMerchantId(Long id, Long merchantId);

    Optional<MerchantStaff> findByIdAndUserId(Long id, Long userId);

    List<MerchantStaff> findByUserIdAndStatus(Long userId, StaffStatus status);

    boolean existsByUserIdAndStatusAndRoleIn(Long userId, StaffStatus status, Collection<String> roles);

    @Query("""
            select new com.merchantplatform.merchant.dto.MerchantMembershipView(
                       ms.id, m.id, m.merchantCode, m.businessName, m.status, ms.role, ms.status)
              from MerchantStaff ms
              join Merchant m on m.id = ms.merchantId
             where ms.userId = :userId
               and ms.status in :statuses
             order by m.businessName, ms.id
            """)
    List<MerchantMembershipView> findMemberships(@Param("userId") Long userId,
                                                 @Param("statuses") Collection<StaffStatus> statuses);

    @Query(value = """
            select new com.merchantplatform.merchant.dto.StaffView(
                       ms.id, u.id, u.firstName, u.lastName, u.mobileNumber, u.email, ms.role, ms.status,
                       u.status, ms.createdAt)
              from MerchantStaff ms
              join IdentityUser u on u.id = ms.userId
             where ms.merchantId = :merchantId
               and ms.status in :statuses
            """,
            countQuery = """
            select count(ms)
              from MerchantStaff ms
             where ms.merchantId = :merchantId
               and ms.status in :statuses
            """)
    Page<StaffView> findStaff(@Param("merchantId") Long merchantId,
                              @Param("statuses") Collection<StaffStatus> statuses,
                              Pageable pageable);

    @Query("""
            select new com.merchantplatform.merchant.dto.StaffView(
                       ms.id, u.id, u.firstName, u.lastName, u.mobileNumber, u.email, ms.role, ms.status,
                       u.status, ms.createdAt)
              from MerchantStaff ms
              join IdentityUser u on u.id = ms.userId
             where ms.id = :staffId
               and ms.merchantId = :merchantId
            """)
    Optional<StaffView> findStaffView(@Param("merchantId") Long merchantId, @Param("staffId") Long staffId);
}
