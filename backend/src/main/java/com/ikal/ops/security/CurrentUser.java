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
        // IKAL_COMPANY is the tenant boundary. It must come from the authenticated
        // user's company, never from a broad role or a supplied/resolved scope.
        if (scopeType == ScopeType.IKAL_COMPANY) {
            return ikalCompanyId.equals(scopeId);
        }
        // SELF is derived from the authenticated identity. It cannot be delegated
        // through an access-scope record or bypassed by a privileged role.
        if (scopeType == ScopeType.SELF) {
            return userId.equals(scopeId);
        }
        return isCeo() || scopes.stream().anyMatch(scope -> scope.matches(scopeType, scopeId));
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

