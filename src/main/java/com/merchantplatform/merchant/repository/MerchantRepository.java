package com.merchantplatform.merchant.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.merchantplatform.merchant.entity.Merchant;
import com.merchantplatform.merchant.enums.MerchantStatus;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {

    boolean existsByMerchantCode(String merchantCode);

    Page<Merchant> findByStatus(MerchantStatus status, Pageable pageable);

    /** {@code SELECT ... FOR UPDATE}: serialises status changes of one merchant. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Merchant m where m.id = :id")
    Optional<Merchant> findByIdForUpdate(@Param("id") Long id);
}
