package com.merchantplatform.customer.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.customer.entity.CustomerFamilyMember;

public interface CustomerFamilyMemberRepository extends JpaRepository<CustomerFamilyMember, Long> {

    Optional<CustomerFamilyMember> findByIdAndCustomerFamilyId(Long id, Long customerFamilyId);

    Optional<CustomerFamilyMember> findByCustomerFamilyIdAndUserId(Long customerFamilyId, Long userId);

    List<CustomerFamilyMember> findByCustomerFamilyIdAndStatusOrderByIdAsc(
            Long customerFamilyId, String status);
}
