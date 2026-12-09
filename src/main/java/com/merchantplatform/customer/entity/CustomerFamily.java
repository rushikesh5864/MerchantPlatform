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
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "customer_families",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_customer_families_owner_user", columnNames = "owner_user_id"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CustomerFamily {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customer_families_seq")
    @SequenceGenerator(
            name = "customer_families_seq",
            sequenceName = "customer_families_id_seq",
            allocationSize = 1)
    private Long id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    public static CustomerFamily create(String name, Long ownerUserId) {
        CustomerFamily family = new CustomerFamily();
        family.name = name;
        family.ownerUserId = ownerUserId;
        family.status = "ACTIVE";
        return family;
    }

    public static CustomerFamily createForOwner(String ownerName, Long ownerUserId) {
        String familyName = ownerName.strip();
        if (!familyName.endsWith("Family")) {
            familyName += "'s Family";
        }
        return create(familyName.substring(0, Math.min(familyName.length(), 150)), ownerUserId);
    }
}
