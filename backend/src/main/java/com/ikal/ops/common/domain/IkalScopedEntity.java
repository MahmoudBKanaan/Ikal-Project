package com.ikal.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class IkalScopedEntity extends BaseEntity {

    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    protected UUID ikalCompanyId;

    protected IkalScopedEntity() {
    }

    protected IkalScopedEntity(UUID ikalCompanyId) {
        this.ikalCompanyId = Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
    }

    public boolean belongsToIkalCompany(UUID ikalCompanyId) {
        return this.ikalCompanyId != null && this.ikalCompanyId.equals(ikalCompanyId);
    }

    public UUID getIkalCompanyId() {
        return ikalCompanyId;
    }
}

