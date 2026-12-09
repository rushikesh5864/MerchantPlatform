package com.merchantplatform.customer.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "customer_family_member_wallet_permissions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_family_member_wallet_permission",
                columnNames = {"family_member_id", "wallet_account_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerFamilyMemberWalletPermission {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "family_member_wallet_permissions_seq")
    @SequenceGenerator(
            name = "family_member_wallet_permissions_seq",
            sequenceName = "customer_family_member_wallet_permissions_id_seq",
            allocationSize = 1)
    private Long id;

    @Column(name = "family_member_id", nullable = false, updatable = false)
    private Long familyMemberId;

    @Column(name = "wallet_account_id", nullable = false, updatable = false)
    private Long walletAccountId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    public static CustomerFamilyMemberWalletPermission grant(Long familyMemberId, Long walletAccountId) {
        CustomerFamilyMemberWalletPermission permission = new CustomerFamilyMemberWalletPermission();
        permission.familyMemberId = familyMemberId;
        permission.walletAccountId = walletAccountId;
        return permission;
    }
}
