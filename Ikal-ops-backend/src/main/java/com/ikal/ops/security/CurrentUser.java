package com.ikal.ops.security;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record CurrentUser(
        UUID userId,
        UUID ikalCompanyId,
        String subject,
        Set<String> permissions,
        Set<ResolvedScope> scopes
) {

    public CurrentUser {
        userId = Objects.requireNonNull(userId, "userId is required");
        ikalCompanyId = Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        subject = Objects.requireNonNull(subject, "subject is required");
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
    }

    public boolean hasPermission(String permissionCode) {
        return permissions.contains(permissionCode);
    }

    public boolean hasScope(ScopeType scopeType, UUID scopeId) {
        return isCeo()
                || (scopeType == ScopeType.IKAL_COMPANY && ikalCompanyId.equals(scopeId))
                || scopes.stream().anyMatch(scope -> scope.matches(scopeType, scopeId));
    }

    public boolean isCeo() {
        return hasPermission("ikal.ceo") || hasPermission("analytics.executive.read");
    }

    public boolean isSystemAdmin() {
        return hasPermission("system.admin") || hasPermission("security.permission.manage");
    }

    public Set<UUID> allowedLegalEntityIds() {
        return allowedScopeIds(ScopeType.LEGAL_ENTITY);
    }

    public Set<UUID> allowedBrandIds() {
        return allowedScopeIds(ScopeType.BRAND);
    }

    public Set<UUID> allowedOutletIds() {
        return allowedScopeIds(ScopeType.OUTLET);
    }

    public Set<UUID> allowedKitchenIds() {
        return allowedScopeIds(ScopeType.KITCHEN);
    }

    private Set<UUID> allowedScopeIds(ScopeType scopeType) {
        return scopes.stream()
                .filter(scope -> scope.type() == scopeType)
                .map(ResolvedScope::resourceId)
                .collect(Collectors.toUnmodifiableSet());
    }
}

