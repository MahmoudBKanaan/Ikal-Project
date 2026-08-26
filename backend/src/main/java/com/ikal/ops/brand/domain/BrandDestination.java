package com.ikal.ops.brand.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "brand_destinations")
public class BrandDestination extends BaseEntity {

    @Column(name = "brand_id", nullable = false, updatable = false)
    private UUID brandId;

    @Enumerated(EnumType.STRING)
    @Column(name = "destination_type", nullable = false, length = 50)
    private BrandDestinationType destinationType;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "label_en", nullable = false, length = 255)
    private String labelEn;

    @Column(name = "label_ar", nullable = false, length = 255)
    private String labelAr;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private BrandDestinationStatus status;

    protected BrandDestination() {}

    public BrandDestination(
            UUID brandId,
            BrandDestinationType destinationType,
            String url,
            String labelEn,
            String labelAr,
            int sortOrder) {
        this.brandId = Objects.requireNonNull(brandId, "brandId is required");
        replace(destinationType, url, labelEn, labelAr, sortOrder);
        this.status = BrandDestinationStatus.ACTIVE;
    }

    public void replace(
            BrandDestinationType destinationType,
            String url,
            String labelEn,
            String labelAr,
            int sortOrder) {
        this.destinationType = Objects.requireNonNull(destinationType, "destinationType is required");
        this.url = requireAllowedUrl(destinationType, url);
        this.labelEn = requireText(labelEn, "labelEn is required");
        this.labelAr = requireText(labelAr, "labelAr is required");
        if (sortOrder < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        this.sortOrder = sortOrder;
    }

    public void changeStatus(BrandDestinationStatus status) {
        this.status = Objects.requireNonNull(status, "status is required");
    }

    public UUID getBrandId() {
        return brandId;
    }

    public BrandDestinationType getDestinationType() {
        return destinationType;
    }

    public String getUrl() {
        return url;
    }

    public String getLabelEn() {
        return labelEn;
    }

    public String getLabelAr() {
        return labelAr;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public BrandDestinationStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String requireAllowedUrl(BrandDestinationType type, String value) {
        String normalized = requireText(value, "url is required");
        try {
            URI uri = new URI(normalized);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(java.util.Locale.ROOT);
            boolean allowed = "https".equals(scheme)
                    || (type == BrandDestinationType.APP_DEEP_LINK && "ikal".equals(scheme));
            if (!allowed || uri.getUserInfo() != null) {
                throw new IllegalArgumentException("url scheme is not allowed");
            }
            if ("https".equals(scheme) && uri.getHost() == null) {
                throw new IllegalArgumentException("https url must include a host");
            }
            return normalized;
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("url is invalid", exception);
        }
    }
}
