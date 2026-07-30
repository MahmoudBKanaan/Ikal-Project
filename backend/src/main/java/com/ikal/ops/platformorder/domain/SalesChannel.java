package com.ikal.ops.platformorder.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;

/** Database-backed sales-channel catalog; channel identities are data, not Java constants. */
@Entity
@Table(name = "sales_channels")
public class SalesChannel extends BaseEntity {
    @Column(name = "code", nullable = false, unique = true, length = 80)
    private String code;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 50)
    private SalesChannelType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private SalesChannelStatus status;

    protected SalesChannel() { }

    public SalesChannel(String code, String nameEn, String nameAr, SalesChannelType type) {
        this.code = requireCode(code);
        this.nameEn = requireName(nameEn, "nameEn");
        this.nameAr = requireName(nameAr, "nameAr");
        this.type = Objects.requireNonNull(type, "type is required");
        this.status = SalesChannelStatus.ACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        String validEn = requireName(nameEn, "nameEn");
        String validAr = requireName(nameAr, "nameAr");
        this.nameEn = validEn;
        this.nameAr = validAr;
    }

    public void changeType(SalesChannelType type) {
        this.type = Objects.requireNonNull(type, "type is required");
    }

    public void activate() { status = SalesChannelStatus.ACTIVE; }
    public void deactivate() { status = SalesChannelStatus.INACTIVE; }
    public boolean isActive() { return status == SalesChannelStatus.ACTIVE && !isDeleted(); }

    public String getCode() { return code; }
    public String getNameEn() { return nameEn; }
    public String getNameAr() { return nameAr; }
    public SalesChannelType getType() { return type; }
    public SalesChannelStatus getStatus() { return status; }

    private static String requireCode(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("code is required");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{0,79}")) {
            throw new IllegalArgumentException("code is invalid");
        }
        return normalized;
    }

    private static String requireName(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 255
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
