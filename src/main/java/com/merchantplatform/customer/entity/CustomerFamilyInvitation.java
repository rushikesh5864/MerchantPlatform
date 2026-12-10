package com.merchantplatform.customer.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "customer_family_invitations")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerFamilyInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customer_family_invitations_seq")
    @SequenceGenerator(
            name = "customer_family_invitations_seq",
            sequenceName = "customer_family_invitations_id_seq",
            allocationSize = 1)
    private Long id;

    @Column(name = "customer_family_id", nullable = false)
    private Long customerFamilyId;

    @Column(name = "invited_by_user_id", nullable = false)
    private Long invitedByUserId;

    @Column(name = "mobile_number", nullable = false, length = 20)
    private String mobileNumber;

    @Column(name = "invited_user_id")
    private Long invitedUserId;

    @Column(name = "relationship", nullable = false, length = 50)
    private String relationship;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "expires_at", nullable = false, columnDefinition = "timestamptz")
    private Instant expiresAt;

    @Column(name = "accepted_at", columnDefinition = "timestamptz")
    private Instant acceptedAt;

    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public static CustomerFamilyInvitation create(
            Long familyId, Long invitedByUserId, String mobileNumber, String relationship, Instant expiresAt) {
        CustomerFamilyInvitation invitation = new CustomerFamilyInvitation();
        invitation.customerFamilyId = familyId;
        invitation.invitedByUserId = invitedByUserId;
        invitation.mobileNumber = mobileNumber;
        invitation.relationship = relationship;
        invitation.status = "PENDING";
        invitation.expiresAt = expiresAt;
        invitation.createdAt = Instant.now();
        return invitation;
    }

    public void addressTo(Long userId) {
        invitedUserId = userId;
    }

    public void accept(Long userId, Instant acceptedAt) {
        invitedUserId = userId;
        status = "ACCEPTED";
        this.acceptedAt = acceptedAt;
    }

    public void reject(Long userId) {
        invitedUserId = userId;
        status = "REJECTED";
    }
}
