package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "user_access_scopes")
public class UserAccessScope extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "access_scope_id", nullable = false, updatable = false)
    private UUID accessScopeId;

    protected UserAccessScope() {
    }

    public UserAccessScope(UUID userId, UUID accessScopeId) {
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.accessScopeId = Objects.requireNonNull(accessScopeId, "accessScopeId is required");
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getAccessScopeId() {
        return accessScopeId;
    }
}
