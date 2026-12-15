package com.merchantplatform.merchant.repository;

import com.merchantplatform.merchant.dto.MerchantWebsiteSectionResponse;
import com.merchantplatform.merchant.entity.MerchantWebsiteSection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface MerchantWebsiteSectionRepository
        extends JpaRepository<MerchantWebsiteSection, Long>,
        JpaSpecificationExecutor<MerchantWebsiteSection> {

    Optional<MerchantWebsiteSection> findByIdAndMerchantId(
            Long id, Long merchantId);

    boolean existsByMerchantIdAndStatusNot(
            Long merchantId, String status);

    long countByMerchantIdAndStatusNot(
            Long merchantId, String status);

    List<MerchantWebsiteSectionResponse> findByMerchantId(Long merchantId);
}
