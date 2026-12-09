package com.merchantplatform.customer.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.customer.entity.CustomerFamilyMemberWalletPermission;

public interface CustomerFamilyMemberWalletPermissionRepository
        extends JpaRepository<CustomerFamilyMemberWalletPermission, Long> {

    @Modifying
    @Query("""
            delete from CustomerFamilyMemberWalletPermission permission
             where permission.familyMemberId = :familyMemberId
            """)
    int deleteByFamilyMemberId(@Param("familyMemberId") Long familyMemberId);

    List<CustomerFamilyMemberWalletPermission> findByFamilyMemberIdOrderByWalletAccountId(
            Long familyMemberId);
}
