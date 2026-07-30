package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "permissions")
public class Permission extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 180)
    private String code;

    @Column(name = "domain", nullable = false, length = 80)
    private String domain;

    @Column(name = "resource", nullable = false, length = 80)
    private String resource;

    @Column(name = "action", nullable = false, length = 80)
    private String action;

    @Column(name = "description_en")
    private String descriptionEn;

    @Column(name = "description_ar")
    private String descriptionAr;

    protected Permission() {
    }

    public Permission(String code, String domain, String resource, String action) {
        this.code = requireText(code, "code is required");
        this.domain = requireText(domain, "domain is required");
        this.resource = requireText(resource, "resource is required");
        this.action = requireText(action, "action is required");
    }

    public void renameDescription(String descriptionEn, String descriptionAr) {
        this.descriptionEn = optionalText(descriptionEn);
        this.descriptionAr = optionalText(descriptionAr);
    }

    public String getCode() {
        return code;
    }

    public String getDomain() {
        return domain;
    }

    public String getResource() {
        return resource;
    }

    public String getAction() {
        return action;
    }

    public String getDescriptionEn() {
        return descriptionEn;
    }

    public String getDescriptionAr() {
        return descriptionAr;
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
