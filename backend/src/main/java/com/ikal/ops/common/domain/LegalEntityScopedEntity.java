package com.ikal.ops.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.Objects;
import java.util.UUID;

@MappedSuperclass
public abstract class LegalEntityScopedEntity extends IkalScopedEntity {

    @Column(name = "legal_entity_id", nullable = false, updatable = false)
    protected UUID legalEntityId;

    protected LegalEntityScopedEntity() {
    }

    protected LegalEntityScopedEntity(UUID ikalCompanyId, UUID legalEntityId) {
        super(ikalCompanyId);
        this.legalEntityId = Objects.requireNonNull(legalEntityId, "legalEntityId is required");
    }

    public boolean belongsToLegalEntity(UUID legalEntityId) {
        return this.legalEntityId != null && this.legalEntityId.equals(legalEntityId);
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }
}

