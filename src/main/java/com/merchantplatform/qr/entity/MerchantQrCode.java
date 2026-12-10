package com.merchantplatform.qr.entity;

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

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "qr_merchant_qr_codes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MerchantQrCode {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "qr_merchant_qr_codes_seq")
    @SequenceGenerator(name = "qr_merchant_qr_codes_seq", sequenceName = "qr_merchant_qr_codes_id_seq",
            allocationSize = 1)
    private Long id;

    @Column(name = "merchant_id", nullable = false, updatable = false)
    private Long merchantId;

    @Column(name = "qr_code", nullable = false, unique = true, length = 255)
    private String qrCode;

    @Column(name = "qr_type", nullable = false, length = 30)
    private String qrType;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "timestamptz")
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false, columnDefinition = "timestamptz")
    private Instant updatedAt;

    public static MerchantQrCode forMerchant(Long merchantId, String qrCode) {
        MerchantQrCode merchantQrCode = new MerchantQrCode();
        merchantQrCode.merchantId = merchantId;
        merchantQrCode.qrCode = qrCode;
        merchantQrCode.qrType = "MERCHANT";
        merchantQrCode.status = "ACTIVE";
        return merchantQrCode;
    }
}
