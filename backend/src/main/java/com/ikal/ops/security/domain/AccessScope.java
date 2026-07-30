package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.security.ScopeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "access_scopes")
public class AccessScope extends IkalScopedEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 50)
    private ScopeType scopeType;

    @Column(name = "scope_id", nullable = false, updatable = false)
    private UUID scopeId;

    @Column(name = "name_en", nullable = false, length = 255)
    private String nameEn;

    @Column(name = "name_ar", length = 255)
    private String nameAr;

    protected AccessScope() {
    }

    public AccessScope(UUID ikalCompanyId, ScopeType scopeType, UUID scopeId, String nameEn, String nameAr) {
        super(ikalCompanyId);
        this.scopeType = Objects.requireNonNull(scopeType, "scopeType is required");
        this.scopeId = Objects.requireNonNull(scopeId, "scopeId is required");
        this.nameEn = requireText(nameEn, "nameEn is required");
        this.nameAr = optionalText(nameAr);
    }

    public boolean matches(ScopeType scopeType, UUID scopeId) {
        return this.scopeType == scopeType && this.scopeId.equals(scopeId);
    }

    public ScopeType getScopeType() {
        return scopeType;
    }

    public UUID getScopeId() {
        return scopeId;
    }

    public String getNameEn() {
        return nameEn;
    }

    public String getNameAr() {
        return nameAr;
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
