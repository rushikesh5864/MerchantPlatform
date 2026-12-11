package com.merchantplatform.customer.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.merchantplatform.customer.entity.CustomerFamilyInvitation;

public interface CustomerFamilyInvitationRepository extends JpaRepository<CustomerFamilyInvitation, Long> {

    List<CustomerFamilyInvitation> findByMobileNumberAndStatusAndExpiresAtAfterOrderByCreatedAtAsc(
            String mobileNumber, String status, Instant now);

    boolean existsByCustomerFamilyIdAndMobileNumberAndStatusAndExpiresAtAfter(
            Long customerFamilyId, String mobileNumber, String status, Instant now);

    @Modifying
    @Query("""
            update CustomerFamilyInvitation invitation
               set invitation.status = 'EXPIRED'
             where invitation.customerFamilyId = :familyId
               and invitation.mobileNumber = :mobileNumber
               and invitation.status = 'PENDING'
               and invitation.expiresAt <= :now
            """)
    int expirePendingInvitations(
            @Param("familyId") Long familyId,
            @Param("mobileNumber") String mobileNumber,
            @Param("now") Instant now);

    boolean existsByCustomerFamilyIdAndInvitedUserIdAndStatusAndExpiresAtAfter(
            Long customerFamilyId, Long invitedUserId, String status, Instant now);

    @Modifying
    @Query("""
            update CustomerFamilyInvitation invitation
               set invitation.invitedUserId = :userId
             where invitation.mobileNumber = :mobileNumber
               and invitation.invitedUserId is null
               and invitation.status = 'PENDING'
               and invitation.expiresAt > :now
            """)
    int associatePendingInvitations(
            @Param("mobileNumber") String mobileNumber,
            @Param("userId") Long userId,
            @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select invitation from CustomerFamilyInvitation invitation where invitation.id = :id")
    Optional<CustomerFamilyInvitation> findByIdForUpdate(@Param("id") Long id);
}
