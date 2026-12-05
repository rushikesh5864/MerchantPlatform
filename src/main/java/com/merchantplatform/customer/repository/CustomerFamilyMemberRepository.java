package com.merchantplatform.customer.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.merchantplatform.customer.entity.CustomerFamilyMember;

public interface CustomerFamilyMemberRepository extends JpaRepository<CustomerFamilyMember, Long> {

    boolean existsByCustomerFamilyIdAndUserId(Long customerFamilyId, Long userId);

    Optional<CustomerFamilyMember> findByIdAndCustomerFamilyId(Long id, Long customerFamilyId);
}
