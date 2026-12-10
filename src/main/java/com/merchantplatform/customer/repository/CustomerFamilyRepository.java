package com.merchantplatform.customer.repository;

import java.util.List;
import java.util.Optional;

import com.merchantplatform.customer.dto.CustomerFamilyMerchantWalletDetails;
import com.merchantplatform.customer.dto.CustomerMerchantResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import com.merchantplatform.customer.entity.CustomerFamily;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerFamilyRepository extends JpaRepository<CustomerFamily, Long> {

    //Optional<CustomerFamily> findFirstByOwnerUserIdOrderByIdAsc(Long ownerUserId);

    Optional<CustomerFamily> findByIdAndOwnerUserId(Long id, Long ownerUserId);

    @Query(value = """
    select
    fm.customer_family_id AS "customerFamilyId",
    fm.user_id As "userId",
    fm.relationship AS "relationship",
    fm.role As "role",
    cfm.merchant_id As "merchantId",
    m.merchant_code AS "merchantCode",
    m.business_name AS "businessName",
    m.mobile_number AS "mobileNo",
    m.business_description AS "businessDescription",
    m.status AS "status"
    FROM app.customer_family_members fm
    JOIN app.customer_family_merchants cfm ON cfm.customer_family_id = fm.customer_family_id
    JOIN app.merchants m on m.id = cfm.merchant_id
    WHERE fm.customer_family_id = :customerFamilyId
    ORDER BY m.business_name
    """, nativeQuery = true)
    List<CustomerFamilyMerchantWalletDetails> findWalletAccountsDetailsByCustomerFamilyId(
            @Param("customerFamilyId") Long customerFamilyId);

}