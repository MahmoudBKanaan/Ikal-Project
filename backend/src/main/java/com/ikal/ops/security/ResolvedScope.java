package com.ikal.ops.security;

import java.util.Objects;
import java.util.UUID;

public record ResolvedScope(
        ScopeType type,
        UUID resourceId,
        String nameEn,
        String nameAr
) {

    public ResolvedScope(ScopeType type, UUID resourceId) {
        this(type, resourceId, null, null);
    }

    public ResolvedScope {
        type = Objects.requireNonNull(type, "type is required");
        resourceId = Objects.requireNonNull(resourceId, "resourceId is required");
        nameEn = normalizeName(nameEn);
        nameAr = normalizeName(nameAr);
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

    @Override
    public boolean equals(Object other) {
        return this == other
                || other instanceof ResolvedScope scope
                && type == scope.type
                && resourceId.equals(scope.resourceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, resourceId);
    }

    private static String normalizeName(String value) {
        if (value == null) return null;
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
