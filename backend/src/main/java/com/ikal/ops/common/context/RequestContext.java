package com.ikal.ops.common.context;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.Scope;
import com.ikal.ops.security.ScopeType;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Per-request context (SKB §15.5).
 *
 * <p>Core fields: {@code requestId}, {@code locale}, {@code direction} (RTL for Arabic, LTR for
 * English), and {@code correlationId} for cross-service / log correlation.
 *
 * <p><strong>Update {@code RequestContext} to include {@code correlationId}.</strong>
 *
 * <p><strong>Add RequestContext tests for request ID, correlation ID, locale, and
 * direction.</strong> Coverage is in {@code RequestContextCoreFieldsTest} (unit + filter path).
 */
public record RequestContext(
        UUID requestId,
        String locale,
        String direction,
        String ipAddress,
        String userAgent,
        String correlationId,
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
        direction = normalizeDirection(direction, locale);
        ipAddress = normalizeOptional(ipAddress);
        userAgent = normalizeOptional(userAgent);
        correlationId = normalizeCorrelationId(correlationId, requestId);
    }

    public static RequestContext anonymous(UUID requestId, String locale) {
        return anonymous(requestId, locale, null, null);
    }

    public static RequestContext anonymous(UUID requestId, String locale, String ipAddress, String userAgent) {
        return anonymous(requestId, locale, null, ipAddress, userAgent, null);
    }

    /**
     * Anonymous context with explicit direction (still normalized to LTR/RTL).
     */
    public static RequestContext anonymous(
            UUID requestId,
            String locale,
            String direction,
            String ipAddress,
            String userAgent) {
        return anonymous(requestId, locale, direction, ipAddress, userAgent, null);
    }

    /**
     * Anonymous context with optional direction and correlation id.
     *
     * <p>When {@code correlationId} is blank, it defaults to {@code requestId} as a string so
     * every request still has a correlation value for logs and downstream calls.
     */
    public static RequestContext anonymous(
            UUID requestId,
            String locale,
            String direction,
            String ipAddress,
            String userAgent,
            String correlationId) {
        return new RequestContext(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                null,
                null,
                null,
                null,
                null,
                null);
    }

    public static RequestContext forUser(UUID requestId, String locale, CurrentUser currentUser) {
        return forUser(requestId, locale, null, null, null, currentUser);
    }

    public static RequestContext forUser(
            UUID requestId,
            String locale,
            String ipAddress,
            String userAgent,
            CurrentUser currentUser) {
        return forUser(requestId, locale, ipAddress, userAgent, null, currentUser);
    }

    public static RequestContext forUser(
            UUID requestId,
            String locale,
            String ipAddress,
            String userAgent,
            String correlationId,
            CurrentUser currentUser) {
        UUID ikalCompanyId = currentUser == null ? null : currentUser.ikalCompanyId();
        return new RequestContext(
                requestId,
                locale,
                null,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                null,
                null,
                null,
                null);
    }

    public RequestContext withIkalCompany(UUID ikalCompanyId) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    public RequestContext withLegalEntity(UUID legalEntityId) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    public RequestContext withBrand(UUID brandId) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    public RequestContext withOutlet(UUID outletId) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    public RequestContext withKitchen(UUID kitchenId) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    /**
     * Returns a copy with an explicit text direction (normalized to LTR/RTL).
     */
    public RequestContext withDirection(String direction) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    /**
     * Returns a copy with an explicit correlation id (blank falls back to request id).
     */
    public RequestContext withCorrelationId(String correlationId) {
        return copy(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    /**
     * Builds {@link ApiMeta} for the current request, reusing locale and direction.
     */
    public ApiMeta toApiMeta() {
        return ApiMeta.of(requestId, Instant.now(), locale, direction);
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

    private static RequestContext copy(
            UUID requestId,
            String locale,
            String direction,
            String ipAddress,
            String userAgent,
            String correlationId,
            CurrentUser currentUser,
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID kitchenId) {
        return new RequestContext(
                requestId,
                locale,
                direction,
                ipAddress,
                userAgent,
                correlationId,
                currentUser,
                ikalCompanyId,
                legalEntityId,
                brandId,
                outletId,
                kitchenId);
    }

    private static String normalizeLocale(String locale) {
        if (locale == null || locale.isBlank()) {
            return ApiMeta.DEFAULT_LOCALE;
        }
        return locale.trim().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static String normalizeDirection(String direction, String normalizedLocale) {
        if (direction == null || direction.isBlank()) {
            return ApiMeta.directionForLocale(normalizedLocale);
        }
        String normalized = direction.trim().toUpperCase(Locale.ROOT);
        if (ApiMeta.DIRECTION_RTL.equals(normalized) || ApiMeta.DIRECTION_LTR.equals(normalized)) {
            return normalized;
        }
        throw new IllegalArgumentException("direction must be LTR or RTL");
    }

    /**
     * Correlation id is required on context for logging/propagation. Blank values fall back to the
     * request id string (SKB §15.5 field always present in practice).
     */
    private static String normalizeCorrelationId(String correlationId, UUID requestId) {
        if (correlationId == null || correlationId.isBlank()) {
            return requestId.toString();
        }
        return correlationId.trim();
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
