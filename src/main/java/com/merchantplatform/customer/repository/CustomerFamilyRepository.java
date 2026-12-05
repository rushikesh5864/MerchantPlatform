package com.merchantplatform.customer.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.merchantplatform.customer.entity.CustomerFamily;

public interface CustomerFamilyRepository extends JpaRepository<CustomerFamily, Long> {

    //Optional<CustomerFamily> findFirstByOwnerUserIdOrderByIdAsc(Long ownerUserId);

    Optional<CustomerFamily> findByIdAndOwnerUserId(Long id, Long ownerUserId);

}