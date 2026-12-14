package com.merchantplatform.merchant.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "merchant_website_sections",
        schema = "app",
        indexes = {
                @Index(name = "idx_website_section_merchant",
                        columnList = "merchant_id, status, display_order")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MerchantWebsiteSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_id", nullable = false)
    private Long merchantId;

    @Column(name = "section_header", nullable = false, columnDefinition = "TEXT")
    private String sectionHeader;

    @Column(name = "section_type", nullable = false, length = 50)
    private String sectionType;

    @Column(name = "section_description", columnDefinition = "TEXT")
    private String sectionDescription;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "images", columnDefinition = "jsonb", nullable = false)
    @Builder.Default
    private List<WebsiteImage> images = new ArrayList<>();

    @Column(name = "alignment", nullable = false, length = 20)
    private String alignment;

    @Column(name = "display_order")
    private Integer displayOrder;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;
}
