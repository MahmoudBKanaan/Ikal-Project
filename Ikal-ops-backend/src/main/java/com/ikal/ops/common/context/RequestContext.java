package com.ikal.ops.common.context;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.Scope;
import com.ikal.ops.security.ScopeType;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record RequestContext(
        UUID requestId,
        String locale,
        String ipAddress,
        String userAgent,
        CurrentUser currentUser,
        UUID ikalCompanyId,
        UUID legalEntityId,
        UUID brandId,
        UUID outletId,
        UUID kitchenId
) {

    public RequestContext {
        requestId = Objects.requireNonNull(requestId, "requestId is required");
        locale = normalizeLocale(locale);
        ipAddress = normalizeOptional(ipAddress);
        userAgent = normalizeOptional(userAgent);
    }

    public static RequestContext anonymous(UUID requestId, String locale) {
        return anonymous(requestId, locale, null, null);
    }

    public static RequestContext anonymous(UUID requestId, String locale, String ipAddress, String userAgent) {
        return new RequestContext(requestId, locale, ipAddress, userAgent, null, null, null, null, null, null);
    }

    public static RequestContext forUser(UUID requestId, String locale, CurrentUser currentUser) {
        return forUser(requestId, locale, null, null, currentUser);
    }

    public static RequestContext forUser(
            UUID requestId,
            String locale,
            String ipAddress,
            String userAgent,
            CurrentUser currentUser) {
        UUID ikalCompanyId = currentUser == null ? null : currentUser.ikalCompanyId();
        return new RequestContext(requestId, locale, ipAddress, userAgent, currentUser, ikalCompanyId, null, null, null, null);
    }

    public RequestContext withIkalCompany(UUID ikalCompanyId) {
        return new RequestContext(requestId, locale, ipAddress, userAgent, currentUser, ikalCompanyId, legalEntityId, brandId, outletId, kitchenId);
    }

    public RequestContext withLegalEntity(UUID legalEntityId) {
        return new RequestContext(requestId, locale, ipAddress, userAgent, currentUser, ikalCompanyId, legalEntityId, brandId, outletId, kitchenId);
    }

    public RequestContext withBrand(UUID brandId) {
        return new RequestContext(requestId, locale, ipAddress, userAgent, currentUser, ikalCompanyId, legalEntityId, brandId, outletId, kitchenId);
    }

    public RequestContext withOutlet(UUID outletId) {
        return new RequestContext(requestId, locale, ipAddress, userAgent, currentUser, ikalCompanyId, legalEntityId, brandId, outletId, kitchenId);
    }

    public RequestContext withKitchen(UUID kitchenId) {
        return new RequestContext(requestId, locale, ipAddress, userAgent, currentUser, ikalCompanyId, legalEntityId, brandId, outletId, kitchenId);
    }

    public Optional<CurrentUser> authenticatedUser() {
        return Optional.ofNullable(currentUser);
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public boolean hasPermission(String permissionCode) {
        return currentUser != null && currentUser.hasPermission(permissionCode);
    }

    public boolean hasScope(ScopeType scopeType, UUID scopeId) {
        return currentUser != null && currentUser.hasScope(scopeType, scopeId);
    }

    public Optional<Scope> selectedScope() {
        if (kitchenId != null) {
            return Optional.of(new Scope(ScopeType.KITCHEN, kitchenId));
        }
        if (outletId != null) {
            return Optional.of(new Scope(ScopeType.OUTLET, outletId));
        }
        if (brandId != null) {
            return Optional.of(new Scope(ScopeType.BRAND, brandId));
        }
        if (legalEntityId != null) {
            return Optional.of(new Scope(ScopeType.LEGAL_ENTITY, legalEntityId));
        }
        if (ikalCompanyId != null) {
            return Optional.of(new Scope(ScopeType.IKAL_COMPANY, ikalCompanyId));
        }
        return Optional.empty();
    }

    public boolean canAccessSelectedScope() {
        return selectedScope()
                .map(scope -> hasScope(scope.type(), scope.resourceId()))
                .orElse(true);
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return ApiMeta.DEFAULT_LOCALE;
        }
        return locale.trim().toLowerCase();
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
