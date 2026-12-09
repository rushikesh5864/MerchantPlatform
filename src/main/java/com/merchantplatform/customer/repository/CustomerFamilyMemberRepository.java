package com.merchantplatform.customer.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.customer.entity.CustomerFamilyMember;

public interface CustomerFamilyMemberRepository extends JpaRepository<CustomerFamilyMember, Long> {

    boolean existsByCustomerFamilyIdAndUserId(Long customerFamilyId, Long userId);

    Optional<CustomerFamilyMember> findByIdAndCustomerFamilyId(Long id, Long customerFamilyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select member from CustomerFamilyMember member
             where member.id = :memberId and member.customerFamilyId = :familyId
            """)
    Optional<CustomerFamilyMember> findByIdAndCustomerFamilyIdForUpdate(
            @Param("memberId") Long memberId, @Param("familyId") Long familyId);
}
