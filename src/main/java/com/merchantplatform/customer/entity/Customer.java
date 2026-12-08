package com.merchantplatform.customer.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import com.merchantplatform.common.enums.RecordStatus;

/**
 * Maps {@code app.customers}: the customer profile of an identity user (one per user).
 * The user is referenced by id only, keeping the customer and identity modules decoupled.
 */
@Entity
@Table(name = "customers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "customers_seq")
    @SequenceGenerator(name = "customers_seq", sequenceName = "customers_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RecordStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    @Column(name = "area", length = 150)
    private String area;

    @Column(name = "pincode", length = 10)
    private String pincode;

    @Column(name = "customer_code", nullable = false, updatable = false, length = 20)
    private String customerCode;

    @Column(name = "dob", length = 10)
    private String dob;

    @Column(name = "gender", length = 7)
    private String gender;

    @Column(name = "qr_code_path", length = 500)
    private String qrCodePath;

    public static Customer create(Long userId, String name, String customerCode, String area, String pincode, String dob, String gender) {
        Customer customer = new Customer();
        customer.userId = userId;
        customer.name = name;
        customer.customerCode = customerCode;
        customer.area = area;
        customer.pincode = pincode;
        customer.status = RecordStatus.ACTIVE;
        customer.dob = dob;
        customer.gender = gender;
        return customer;
    }
}
