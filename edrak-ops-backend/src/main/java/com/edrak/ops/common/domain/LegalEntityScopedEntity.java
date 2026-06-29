package com.edrak.ops.common.domain;

import jakarta.persistence.MappedSuperclass;
import java.util.UUID;

@MappedSuperclass
public abstract class LegalEntityScopedEntity extends EdrakScopedEntity {

    protected UUID legalEntityId;

    protected LegalEntityScopedEntity() {
    }

    protected LegalEntityScopedEntity(UUID edrakCompanyId, UUID legalEntityId) {
        super(edrakCompanyId);
        this.legalEntityId = legalEntityId;
    }

    public boolean belongsToLegalEntity(UUID legalEntityId) {
        return this.legalEntityId != null && this.legalEntityId.equals(legalEntityId);
    }
}

