package com.merchantplatform.merchant.entity;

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

import com.merchantplatform.common.enums.RecordStatus;

/**
 * Maps {@code app.merchant_categories}. Reference data seeded by database/seed/002_merchant_categories.sql.
 */
@Entity
@Table(name = "merchant_categories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "merchant_categories_seq")
    @SequenceGenerator(name = "merchant_categories_seq", sequenceName = "merchant_categories_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "code", nullable = false, length = 50)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private RecordStatus status;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;
}
