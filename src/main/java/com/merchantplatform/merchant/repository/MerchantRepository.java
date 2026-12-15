package com.merchantplatform.merchant.repository;

import java.util.List;
import java.util.Optional;

import aj.org.objectweb.asm.commons.Remapper;
import com.merchantplatform.merchant.dto.MerchantCategoryDetailsDto;
import com.merchantplatform.merchant.dto.MerchantDto;
import com.merchantplatform.merchant.dto.MerchantSearchProjection;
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

    @Query(
            value = """
            SELECT m.merchant_code AS merchantCode,
                   m.business_name AS businessName,
                   m.business_description AS businessDescription,
                   m.mobile_number AS mobileNumber,
                   m.status AS status
            FROM app.merchants m
            WHERE LOWER(m.business_name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR m.merchant_code LIKE CONCAT('%', :search, '%')
               OR m.mobile_number LIKE CONCAT('%', :search, '%')
               OR LOWER(m.business_description) LIKE LOWER(CONCAT('%', :search, '%'))
               OR m.status LIKE CONCAT('%', :search, '%')
            ORDER BY m.business_name, m.id
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM app.merchants m
            WHERE LOWER(m.business_name) LIKE LOWER(CONCAT('%', :search, '%'))
               OR m.merchant_code LIKE CONCAT('%', :search, '%')
               OR m.mobile_number LIKE CONCAT('%', :search, '%')
               OR LOWER(m.business_description) LIKE LOWER(CONCAT('%', :search, '%'))
               OR m.status LIKE CONCAT('%', :search, '%')
            """,
            nativeQuery = true)
    Page<MerchantSearchProjection> searchMerchants(
            @Param("search") String search,
            Pageable pageable);

    @Query(
            value = """
                    select m.category_id, m.owner_user_id, m.business_name,
                    m.business_description, m.mobile_number,m.status, m.merchant_code,
                    mc.code, mc.name, mc.description
                    FROM app.merchants m
                    JOIN app.merchant_categories mc on mc.id = m.category_id
                    where mc.code = :categoryCode
                    order by m.id desc
                    """
            , nativeQuery = true)
    Page<MerchantCategoryDetailsDto> getMerchantDetailsByCategoryCode(@Param("categoryCode") String categoryCode,
            Pageable pageable);

    Optional<Merchant> findByMerchantCode(String merchantCode);
}
