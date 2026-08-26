package com.ikal.ops.organization.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "departments")
public class Department extends IkalScopedEntity {

    @Column(name = "legal_entity_id", nullable = false)
    private UUID legalEntityId;

    @Column(name = "brand_id", nullable = false)
    private UUID brandId;

    @Column(name = "parent_id")
    private UUID parentId;

    @Column(name = "code", nullable = false, length = 100)
    private String code;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", nullable = false, length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private OrganizationalStatus status;

    protected Department() {
    }

    public Department(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            String code,
            String nameEn,
            String nameAr,
            UUID parentId) {
        super(ikalCompanyId);
        this.legalEntityId = requireId(legalEntityId, "legalEntityId is required");
        this.brandId = requireId(brandId, "brandId is required");
        this.code = normalizeCode(code);
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
        this.parentId = parentId;
        this.status = OrganizationalStatus.ACTIVE;
        rejectSelfParent();
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = requireText(nameAr, "nameAr is required");
    }

    public void reparent(UUID parentId) {
        this.parentId = parentId;
        rejectSelfParent();
    }

    public void activate() {
        this.status = OrganizationalStatus.ACTIVE;
    }

    public void deactivate() {
        this.status = OrganizationalStatus.INACTIVE;
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public UUID getParentId() {
        return parentId;
    }

    public String getCode() {
        return code;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
    }

    public OrganizationalStatus getStatus() {
        return status;
    }

    private void rejectSelfParent() {
        if (getId() != null && getId().equals(parentId)) {
            throw new IllegalArgumentException("department cannot be its own parent");
        }
    }

    public static String normalizeCode(String code) {
        return requireText(code, "code is required").toLowerCase(Locale.ROOT);
    }

    private static UUID requireId(UUID value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
