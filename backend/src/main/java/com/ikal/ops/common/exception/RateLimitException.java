package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Signals that a client exceeded a rate limit (SKB §9.2, §15.4 — rate limit exception).
 *
 * <p><strong>Add {@code RateLimitException}.</strong>
 *
 * <p>Thrown when login, OTP, public form, file upload, password reset, or other throttled endpoints
 * exceed allowed request rates. Used so clients receive a stable, localized
 * {@code rate_limit.exceeded} API outcome without leaking bucket internals.
 *
 * <p>The stable API code is always {@link ErrorCodes#RATE_LIMIT_EXCEEDED}; finer client copy uses
 * catalog message keys such as {@code rate_limit.login} or {@code rate_limit.otp}. Localized
 * mapping is handled by {@link RateLimitErrorLocalizer} / {@link GlobalExceptionHandler}.
 *
 * <p>Never put internal rate-limit bucket keys, raw IP/device fingerprints, remaining counters that
 * aid abuse, secrets, SQL, or stack traces in the message exposed to clients.
 */
public class RateLimitException extends RuntimeException {

    private final String messageKey;
    private final RateLimitCategory category;

    private RateLimitException(RateLimitCategory category, String messageKey, String detail) {
        super(detail == null || detail.isBlank() ? defaultDetail(category, messageKey) : detail);
        this.category = category;
        this.messageKey = normalizeMessageKey(messageKey);
    }

    /**
     * Generic rate-limit failure (catalog key {@code error.rate_limit.exceeded}).
     */
    public static RateLimitException generic() {
        return new RateLimitException(RateLimitCategory.GENERIC, null, null);
    }

    /**
     * Known rate-limit category mapped to a catalog key.
     */
    public static RateLimitException of(RateLimitCategory category) {
        Objects.requireNonNull(category, "category is required");
        return new RateLimitException(category, null, null);
    }

    /**
     * Explicit catalog message key (e.g. {@code rate_limit.login}).
     */
    public static RateLimitException forMessageKey(String messageKey) {
        Objects.requireNonNull(messageKey, "messageKey is required");
        return new RateLimitException(null, messageKey, null);
    }

    public static RateLimitException login() {
        return of(RateLimitCategory.LOGIN);
    }

    public static RateLimitException otp() {
        return of(RateLimitCategory.OTP);
    }

    public static RateLimitException publicForm() {
        return of(RateLimitCategory.PUBLIC_FORM);
    }

    public static RateLimitException fileUpload() {
        return of(RateLimitCategory.FILE_UPLOAD);
    }

    public static RateLimitException passwordReset() {
        return of(RateLimitCategory.PASSWORD_RESET);
    }

    /**
     * Soft generic helper catalog text ({@code rate_limit.generic}).
     */
    public static RateLimitException genericRetry() {
        return of(RateLimitCategory.GENERIC_RETRY);
    }

    public Optional<RateLimitCategory> category() {
        return Optional.ofNullable(category);
    }

    public Optional<String> messageKey() {
        return Optional.ofNullable(messageKey);
    }

    /**
     * Resolved catalog key for localization (explicit key, category key, or generic rate-limit key).
     */
    public String resolvedMessageKey() {
        if (messageKey != null) {
            return messageKey;
        }
        if (category != null) {
            return category.messageKey();
        }
        return ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED);
    }

    private static String defaultDetail(RateLimitCategory category, String messageKey) {
        if (messageKey != null) {
            return messageKey;
        }
        if (category != null) {
            return category.messageKey();
        }
        return "rate_limit.exceeded";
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

    /**
     * Known rate-limit categories with catalog keys (login, OTP, forms, uploads, …).
     */
    public enum RateLimitCategory {
        /**
         * Generic exceeded limit — maps to the standard API message key {@code error.rate_limit.exceeded}.
         * (Distinct from the softer {@code rate_limit.generic} catalog helper.)
         */
        GENERIC(ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED)),
        /** Soft generic helper text ({@code rate_limit.generic}). */
        GENERIC_RETRY("rate_limit.generic"),
        LOGIN(MessageCatalog.RATE_LIMIT_LOGIN),
        OTP(MessageCatalog.RATE_LIMIT_OTP),
        PUBLIC_FORM(MessageCatalog.RATE_LIMIT_PUBLIC_FORM),
        FILE_UPLOAD(MessageCatalog.RATE_LIMIT_FILE_UPLOAD),
        PASSWORD_RESET("rate_limit.password_reset");

        private final String messageKey;

        RateLimitCategory(String messageKey) {
            this.messageKey = messageKey;
        }

        public String messageKey() {
            return messageKey;
        }
    }
}
