package com.merchantplatform.merchant.repository;

import com.merchantplatform.merchant.entity.MerchantBusinessHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MerchantBusinessHoursRepository
        extends JpaRepository<MerchantBusinessHours, Long> {

    List<MerchantBusinessHours> findByMerchantIdOrderByDayOfWeekAsc(
            Long merchantId);

    void deleteByMerchantId(Long merchantId);
}
