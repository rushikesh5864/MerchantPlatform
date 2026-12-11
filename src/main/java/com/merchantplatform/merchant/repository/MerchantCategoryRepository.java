package com.merchantplatform.merchant.repository;

import java.util.List;
import java.util.Optional;

import com.merchantplatform.identity.dto.CategoryResponse;
import com.merchantplatform.identity.dto.CategorySearchResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.common.enums.RecordStatus;
import com.merchantplatform.merchant.entity.MerchantCategory;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MerchantCategoryRepository extends JpaRepository<MerchantCategory, Long> {

    Optional<MerchantCategory> findByCodeAndStatus(String code, RecordStatus status);

    List<MerchantCategory> findByStatusOrderByNameAsc(RecordStatus status);

    @Query(value = """
            select mc.id, mc.code, mc.name, mc.description, mc.status
            from app.merchant_categories mc
            where LOWER(mc.code) like LOWER(CONCAT('%', :search, '%'))
            or LOWER(mc.name) like LOWER(CONCAT('%', :search, '%'))
            or LOWER(mc.description) like LOWER(CONCAT('%', :search, '%'))
        """, nativeQuery = true)
    Page<CategorySearchResponse> searchCategories(@Param("search") String search, Pageable pageable);

}