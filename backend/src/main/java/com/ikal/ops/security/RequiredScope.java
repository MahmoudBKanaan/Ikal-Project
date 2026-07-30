package com.ikal.ops.security;

import java.util.Objects;
import java.util.UUID;

public record RequiredScope(
        ScopeType type,
        UUID resourceId
) {

    public RequiredScope {
        type = Objects.requireNonNull(type, "type is required");
        resourceId = Objects.requireNonNull(resourceId, "resourceId is required");
    }

    public static RequiredScope of(ScopeType type, UUID resourceId) {
        return new RequiredScope(type, resourceId);
    }

    public static RequiredScope ikalCompany(UUID ikalCompanyId) {
        return of(ScopeType.IKAL_COMPANY, ikalCompanyId);
    }

    public static RequiredScope legalEntity(UUID legalEntityId) {
        return of(ScopeType.LEGAL_ENTITY, legalEntityId);
    }

    public static RequiredScope brand(UUID brandId) {
        return of(ScopeType.BRAND, brandId);
    }

    public static RequiredScope outlet(UUID outletId) {
        return of(ScopeType.OUTLET, outletId);
    }

    public static RequiredScope kitchen(UUID kitchenId) {
        return of(ScopeType.KITCHEN, kitchenId);
    }

    /** Identity scope whose resource id is the owning AppUser id. */
    public static RequiredScope self(UUID appUserId) {
        return of(ScopeType.SELF, appUserId);
    }

    public boolean isSatisfiedBy(CurrentUser user) {
        return user != null && user.hasScope(type, resourceId);
    }

    public Scope toScope() {
        return new Scope(type, resourceId);
    }

    public ResolvedScope toResolvedScope() {
        return new ResolvedScope(type, resourceId);
    }
}
