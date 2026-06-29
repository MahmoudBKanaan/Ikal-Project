package com.edrak.ops.security;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record CurrentUser(
        UUID userId,
        String subject,
        String email,
        Set<String> permissions,
        Set<Scope> scopes
) {

    public CurrentUser {
        permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
        scopes = scopes == null ? Set.of() : Set.copyOf(scopes);
    }

    public boolean hasPermission(String permissionCode) {
        return permissions.contains(permissionCode);
    }

    public boolean hasScope(ScopeType scopeType, UUID scopeId) {
        return scopes.contains(new Scope(scopeType, scopeId));
    }

    public boolean isCeo() {
        return hasPermission("edrak.ceo") || hasPermission("analytics.executive.read");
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
                .map(Scope::resourceId)
                .collect(Collectors.toUnmodifiableSet());
    }
}

