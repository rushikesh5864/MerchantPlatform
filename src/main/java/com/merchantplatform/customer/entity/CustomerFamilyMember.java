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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "customer_family_members")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerFamilyMember {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customer_family_members_seq")
    @SequenceGenerator(
            name = "customer_family_members_seq",
            sequenceName = "customer_family_members_id_seq",
            allocationSize = 1)
    private Long id;

    @Column(name = "customer_family_id", nullable = false)
    private Long customerFamilyId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "relationship", length = 50)
    private String relationship;

    @Column(name = "role", nullable = false, length = 30)
    private String role;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @Column(name = "joined_at", columnDefinition = "timestamptz")
    private Instant joinedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    public static CustomerFamilyMember create(Long familyId, Long userId, String relationship) {
        CustomerFamilyMember member = new CustomerFamilyMember();
        member.customerFamilyId = familyId;
        member.userId = userId;
        member.relationship = relationship;
        member.role = "MEMBER";
        member.status = "ACTIVE";
        member.joinedAt = Instant.now();
        return member;
    }

    public void reactivate(String relationship) {
        this.relationship = relationship;
        this.status = "ACTIVE";
        this.joinedAt = Instant.now();
    }

    public void deactivate() {
        this.status = "INACTIVE";
    }
}
