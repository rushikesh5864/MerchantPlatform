package com.merchantplatform.merchant.repository;

import java.util.Optional;

import com.merchantplatform.merchant.dto.AddressResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import com.merchantplatform.merchant.entity.MerchantAddress;

public interface MerchantAddressRepository extends JpaRepository<MerchantAddress, Long> {

    Optional<MerchantAddress> findFirstByMerchantIdAndPrimaryTrue(Long merchantId);

    Optional<AddressResponse> findByMerchantIdAndPrimaryTrue(Long merchantId);
}
