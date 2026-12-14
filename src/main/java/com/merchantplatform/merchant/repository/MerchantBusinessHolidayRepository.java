package com.merchantplatform.merchant.repository;

import com.merchantplatform.merchant.entity.MerchantBusinessHoliday;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MerchantBusinessHolidayRepository
        extends JpaRepository<MerchantBusinessHoliday, Long> {

    List<MerchantBusinessHoliday>
    findByMerchantIdAndHolidayDateGreaterThanEqualOrderByHolidayDateAsc(
            Long merchantId, LocalDate date);

    Optional<MerchantBusinessHoliday> findByMerchantIdAndHolidayDate(
            Long merchantId, LocalDate date);

    Optional<MerchantBusinessHoliday> findByIdAndMerchantId(
            Long id, Long merchantId);
}