package com.ikal.ops.security;

import java.util.Objects;
import java.util.UUID;

public record ResolvedScope(
        ScopeType type,
        UUID resourceId
) {

    public ResolvedScope {
        type = Objects.requireNonNull(type, "type is required");
        resourceId = Objects.requireNonNull(resourceId, "resourceId is required");
    }

    public static ResolvedScope of(ScopeType type, UUID resourceId) {
        return new ResolvedScope(type, resourceId);
    }

    public boolean matches(ScopeType type, UUID resourceId) {
        return this.type == type && this.resourceId.equals(resourceId);
    }

    public Scope toScope() {
        return new Scope(type, resourceId);
    }

    public RequiredScope toRequiredScope() {
        return new RequiredScope(type, resourceId);
    }
}
