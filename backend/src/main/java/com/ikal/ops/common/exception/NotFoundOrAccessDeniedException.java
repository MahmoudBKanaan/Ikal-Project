package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ErrorCodes;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Signals that a resource is not visible to the caller (SKB §9.3, §13.5, §15.4).
 *
 * <p><strong>Add {@code NotFoundOrAccessDeniedException}.</strong>
 *
 * <p>Services throw this when a scoped read/update target is not visible — either missing or
 * outside the caller's permission/scope — so APIs return a single
 * <strong>not-found-or-access-denied</strong> outcome and avoid resource enumeration.
 *
 * <p>The stable API code is always {@link ErrorCodes#NOT_FOUND_OR_ACCESS_DENIED}. Localized mapping
 * is handled by {@link NotFoundOrAccessDeniedErrorLocalizer} / {@link GlobalExceptionHandler}.
 *
 * <p>Prefer this over separate “not found” vs “access denied” for scoped business resources. Use
 * plain not-found only when revealing absence is safe. Do not put secrets, SQL, stack traces, or
 * permission codes in the client-facing detail.
 */
public class NotFoundOrAccessDeniedException extends RuntimeException {

    private final String resourceType;
    private final String messageKey;

    private NotFoundOrAccessDeniedException(String resourceType, String messageKey, String detail) {
        super(detail == null || detail.isBlank() ? defaultDetail(resourceType, messageKey) : detail);
        this.resourceType = normalizeToken(resourceType);
        this.messageKey = normalizeMessageKey(messageKey);
    }

    /**
     * Generic not-found-or-access-denied (catalog key {@code error.not_found_or_access_denied}).
     */
    public static NotFoundOrAccessDeniedException generic() {
        return new NotFoundOrAccessDeniedException(null, null, null);
    }

    /**
     * Resource-scoped variant. Resolves {@code {resourceType}.not_found_or_access_denied} when
     * present in the message catalog (e.g. {@code order}, {@code brand}).
     */
    public static NotFoundOrAccessDeniedException forResource(String resourceType) {
        Objects.requireNonNull(resourceType, "resourceType is required");
        return new NotFoundOrAccessDeniedException(resourceType, null, null);
    }

    /**
     * Explicit catalog message key (e.g. {@code order.not_found_or_access_denied}).
     */
    public static NotFoundOrAccessDeniedException forMessageKey(String messageKey) {
        Objects.requireNonNull(messageKey, "messageKey is required");
        return new NotFoundOrAccessDeniedException(null, messageKey, null);
    }

    public Optional<String> resourceType() {
        return Optional.ofNullable(resourceType);
    }

    public Optional<String> messageKey() {
        return Optional.ofNullable(messageKey);
    }

    /**
     * Resolved catalog key for localization (explicit key, resource-derived key, or generic key).
     */
    public String resolvedMessageKey() {
        if (messageKey != null) {
            return messageKey;
        }
        if (resourceType != null) {
            return NotFoundOrAccessDeniedErrorLocalizer.messageKeyForResource(resourceType);
        }
        return ErrorCodes.messageKey(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED);
    }

    private static String defaultDetail(String resourceType, String messageKey) {
        if (messageKey != null && !messageKey.isBlank()) {
            return messageKey.trim().toLowerCase(Locale.ROOT);
        }
        if (resourceType != null && !resourceType.isBlank()) {
            return resourceType.trim().toLowerCase(Locale.ROOT).replace('-', '_')
                    + ".not_found_or_access_denied";
        }
        return "not_found_or_access_denied";
    }

    private static String normalizeToken(String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException("resourceType must not be blank");
        }
        String trimmed = value.trim();
        if (!trimmed.matches("[A-Za-z][A-Za-z0-9 _-]*")) {
            throw new IllegalArgumentException("resourceType must be a simple snake_case token");
        }
        String normalized = trimmed
                .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .replaceAll("[\\s-]+", "_")
                .toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z][a-z0-9_]*")) {
            throw new IllegalArgumentException("resourceType must be a simple snake_case token");
        }
        return normalized;
    }

    private static String normalizeMessageKey(String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException("messageKey must not be blank");
        }
        String trimmed = value.trim();
        if (!trimmed.equals(trimmed.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("messageKey must be lowercase");
        }
        String normalized = trimmed;
        if (!normalized.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) {
            throw new IllegalArgumentException("messageKey must be a stable dot-separated catalog key");
        }
        return normalized;
    }
}
