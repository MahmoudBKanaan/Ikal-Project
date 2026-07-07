package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "roles")
public class Role extends IkalScopedEntity {

    @Column(name = "code", nullable = false, length = 100)
    private String code;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", length = 255)
    private String nameAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private RoleStatus status;

    protected Role() {
    }

    public Role(UUID ikalCompanyId, String code, String nameEn, String nameAr) {
        super(ikalCompanyId);
        this.code = requireText(code, "code is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = optionalText(nameAr);
        this.status = RoleStatus.ACTIVE;
    }

    public void activate() {
        this.status = RoleStatus.ACTIVE;
    }

    public void deactivate(String reason) {
        requireText(reason, "reason is required");
        this.status = RoleStatus.INACTIVE;
    }

    public void rename(String nameEn, String nameAr) {
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = optionalText(nameAr);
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

    public RoleStatus getStatus() {
        return status;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
