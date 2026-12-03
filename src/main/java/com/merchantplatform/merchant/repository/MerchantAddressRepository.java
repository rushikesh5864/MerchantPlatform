package com.merchantplatform.merchant.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.merchant.entity.MerchantAddress;

public interface MerchantAddressRepository extends JpaRepository<MerchantAddress, Long> {

    Optional<MerchantAddress> findFirstByMerchantIdAndPrimaryTrue(Long merchantId);
}
