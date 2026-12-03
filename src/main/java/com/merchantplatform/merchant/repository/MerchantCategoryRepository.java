package com.merchantplatform.merchant.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.merchant.entity.MerchantCategory;

public interface MerchantCategoryRepository extends JpaRepository<MerchantCategory, Long> {

    Optional<MerchantCategory> findByCodeAndStatus(String code, RecordStatus status);

    List<MerchantCategory> findByStatusOrderByNameAsc(RecordStatus status);
}
