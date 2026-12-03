package com.merchantplatform.merchant.entity;

import java.math.BigDecimal;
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

/**
 * Maps {@code app.merchant_addresses}.
 */
@Entity
@Table(name = "merchant_addresses")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantAddress {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "merchant_addresses_seq")
    @SequenceGenerator(name = "merchant_addresses_seq", sequenceName = "merchant_addresses_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private Long merchantId;

    @Column(name = "address_line1", nullable = false, length = 255)
    private String addressLine1;

    @Column(name = "address_line2", length = 255)
    private String addressLine2;

    @Column(name = "city", nullable = false, length = 100)
    private String city;

    @Column(name = "state", nullable = false, length = 100)
    private String state;

    @Column(name = "pincode", nullable = false, length = 20)
    private String pincode;

    @Column(name = "latitude", precision = 10, scale = 7, columnDefinition = "numeric(10,7)")
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7, columnDefinition = "numeric(10,7)")
    private BigDecimal longitude;

    @Column(name = "is_primary", nullable = false, columnDefinition = "boolean")
    private boolean primary;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    public static MerchantAddress primary(Long merchantId, String line1, String line2, String city, String state,
                                          String pincode, BigDecimal latitude, BigDecimal longitude) {
        MerchantAddress address = new MerchantAddress();
        address.merchantId = merchantId;
        address.addressLine1 = line1;
        address.addressLine2 = line2;
        address.city = city;
        address.state = state;
        address.pincode = pincode;
        address.latitude = latitude;
        address.longitude = longitude;
        address.primary = true;
        return address;
    }
}
