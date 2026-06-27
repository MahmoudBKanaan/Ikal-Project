package com.edrak.ops.common.domain;

import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class EdrakScopedEntity extends BaseEntity {

    protected UUID edrakCompanyId;

    public boolean belongsToEdrakCompany(UUID edrakCompanyId) {
        return this.edrakCompanyId != null && this.edrakCompanyId.equals(edrakCompanyId);
    }
}

