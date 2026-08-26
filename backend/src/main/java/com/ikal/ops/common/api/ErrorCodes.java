package com.ikal.ops.common.api;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Stable API error codes for common error categories (SKB §9.5, §15.2–§15.4).
 *
 * <p><strong>Add error message codes for all common error categories.</strong>
 *
 * <p>Each code:
 *
 * <ul>
 *   <li>Is a stable, dot-separated API identifier returned in {@link ApiError#code()}
 *   <li>Maps to an i18n message key for EN/AR catalogs ({@link #messageKey(String)})
 *   <li>Belongs to a {@link Category} aligned with GlobalExceptionHandler / SKB exception types
 * </ul>
 *
 * <p>Do not put stack traces, SQL, tokens, or secrets in messages associated with these codes.
 *
 * <p><strong>Ensure production never returns SQL errors.</strong> Database and data-access failures
 * use {@link #INTERNAL_ERROR} with catalog text only — never raw SQL or vendor messages.
 *
 * <p><strong>Ensure production never returns token contents.</strong> Authentication failures use
 * {@link #AUTHENTICATION_FAILED} (and related catalog keys) — never embed JWT, bearer, refresh,
 * OTP, or reset-token values in messages associated with these codes.
 *
 * <p><strong>Ensure production never returns internal secret references.</strong> Never embed
 * secret-manager ARNs, KMS ARNs, passwords, API keys, private keys, or connection-string
 * credentials in messages associated with these codes. Unexpected failures use {@link
 * #INTERNAL_ERROR} catalog text only.
 */
public final class ErrorCodes {

    // --- Validation / request ---

    /** Bean Validation / constraint failures on request DTOs. */
    public static final String VALIDATION_FAILED = "validation.failed";

    /** Malformed request, illegal argument, or non-field request shape errors. */
    public static final String REQUEST_INVALID = "request.invalid";
    public static final String REQUEST_BODY_TOO_LARGE = "request.body_too_large";

    // --- Security ---

    /** Caller is not authenticated (missing/invalid/expired credentials). */
    public static final String AUTHENTICATION_FAILED = "security.authentication_failed";
    public static final String CUSTOMER_LOGIN_EMAIL_NOT_REGISTERED =
            "security.customer_login.email_not_registered";
    public static final String CUSTOMER_LOGIN_USERNAME_NOT_REGISTERED =
            "security.customer_login.username_not_registered";
    public static final String CUSTOMER_LOGIN_MOBILE_NOT_REGISTERED =
            "security.customer_login.mobile_not_registered";
    public static final String CUSTOMER_LOGIN_WRONG_PASSWORD =
            "security.customer_login.wrong_password";
    public static final String PASSWORD_RESET_INVALID = "security.password.reset.invalid";
    public static final String PASSWORD_RESET_USED = "security.password.reset.used";

    /** Authenticated caller lacks permission or scope. */
    public static final String SECURITY_ACCESS_DENIED = "security.access_denied";

    // --- Resource access ---

    /** Resource does not exist (when enumeration is acceptable). */
    public static final String RESOURCE_NOT_FOUND = "resource.not_found";

    /**
     * Preferred for scoped resources: hide existence when the caller may lack access (SKB security
     * pattern).
     */
    public static final String NOT_FOUND_OR_ACCESS_DENIED = "resource.not_found_or_access_denied";

    /** Optimistic lock / version conflict or conflicting state. */
    public static final String RESOURCE_CONFLICT = "resource.conflict";

    // --- Domain / business ---

    /** Domain invariant or business rule failed (state transition, totals, eligibility, …). */
    public static final String BUSINESS_RULE_VIOLATION = "business.rule_violation";
    public static final String DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE =
            "delivery.address_outside_service_zone";

    // --- Integration / upload / rate limit ---

    /** Downstream provider or integration failure. */
    public static final String INTEGRATION_ERROR = "integration.error";

    /** File upload validation, scan, storage, or completion failure. */
    public static final String UPLOAD_FAILED = "upload.failed";

    /** Client exceeded rate limits (login, OTP, public forms, uploads, …). */
    public static final String RATE_LIMIT_EXCEEDED = "rate_limit.exceeded";

    // --- Server ---

    /** Unexpected server error (never expose internal details in production). */
    public static final String INTERNAL_ERROR = "internal.error";

    /**
     * High-level categories matching SKB §15.4 exception groups and related API hardening.
     */
    public enum Category {
        VALIDATION,
        REQUEST,
        AUTHENTICATION,
        AUTHORIZATION,
        NOT_FOUND,
        CONFLICT,
        BUSINESS_RULE,
        INTEGRATION,
        UPLOAD,
        RATE_LIMIT,
        INTERNAL
    }

    private static final Map<String, Definition> DEFINITIONS = buildDefinitions();

    private ErrorCodes() {
    }

    /**
     * All standard common error codes (stable API surface).
     */
    public static Set<String> standardCodes() {
        return DEFINITIONS.keySet();
    }

    /**
     * Returns the i18n message key for a standard error code, or the code itself if unknown.
     */
    public static String messageKey(String errorCode) {
        Definition definition = DEFINITIONS.get(errorCode);
        if (definition == null) {
            return errorCode;
        }
        return definition.messageKey();
    }

    /**
     * Returns the category for a known standard code.
     */
    public static Optional<Category> category(String errorCode) {
        Definition definition = DEFINITIONS.get(errorCode);
        return definition == null ? Optional.empty() : Optional.of(definition.category());
    }

    /**
     * Returns {@code true} when {@code errorCode} is one of the standard common codes.
     */
    public static boolean isStandardCode(String errorCode) {
        return errorCode != null && DEFINITIONS.containsKey(errorCode);
    }

    /**
     * Suggested HTTP status for documentation and default handler mapping (not a hard transport
     * contract for every use).
     */
    public static Optional<Integer> suggestedHttpStatus(String errorCode) {
        Definition definition = DEFINITIONS.get(errorCode);
        return definition == null ? Optional.empty() : Optional.of(definition.suggestedHttpStatus());
    }

    /**
     * Human-readable English description of the category (for docs/tests; clients use message
     * bundles).
     */
    public static String categoryDescription(Category category) {
        Objects.requireNonNull(category, "category is required");
        return switch (category) {
            case VALIDATION -> "Request field validation failures";
            case REQUEST -> "Malformed or invalid requests";
            case AUTHENTICATION -> "Authentication failures";
            case AUTHORIZATION -> "Permission or scope denials";
            case NOT_FOUND -> "Missing resources or hidden not-found/access-denied";
            case CONFLICT -> "Version or state conflicts";
            case BUSINESS_RULE -> "Domain and business rule violations";
            case INTEGRATION -> "External integration failures";
            case UPLOAD -> "File upload failures";
            case RATE_LIMIT -> "Rate limit exceeded";
            case INTERNAL -> "Unexpected server errors";
        };
    }

    /**
     * All standard codes for a category (ordered registration order).
     */
    public static Set<String> codesForCategory(Category category) {
        Objects.requireNonNull(category, "category is required");
        Set<String> codes = new LinkedHashSet<>();
        for (Map.Entry<String, Definition> entry : DEFINITIONS.entrySet()) {
            if (entry.getValue().category() == category) {
                codes.add(entry.getKey());
            }
        }
        return Collections.unmodifiableSet(codes);
    }

    /**
     * Ensures every SKB common category has at least one registered code.
     */
    public static Set<Category> allCategories() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(Category.values())));
    }

    private static Map<String, Definition> buildDefinitions() {
        Map<String, Definition> map = new LinkedHashMap<>();
        register(map, VALIDATION_FAILED, "error.validation.failed", Category.VALIDATION, 400);
        register(map, REQUEST_INVALID, "error.request.invalid", Category.REQUEST, 400);
        register(map, REQUEST_BODY_TOO_LARGE, "error.request.body_too_large", Category.REQUEST, 413);
        register(
                map,
                AUTHENTICATION_FAILED,
                "error.security.authentication_failed",
                Category.AUTHENTICATION,
                401);
        register(map, CUSTOMER_LOGIN_EMAIL_NOT_REGISTERED,
                "error.security.customer_login.email_not_registered", Category.AUTHENTICATION, 401);
        register(map, CUSTOMER_LOGIN_USERNAME_NOT_REGISTERED,
                "error.security.customer_login.username_not_registered", Category.AUTHENTICATION, 401);
        register(map, CUSTOMER_LOGIN_MOBILE_NOT_REGISTERED,
                "error.security.customer_login.mobile_not_registered", Category.AUTHENTICATION, 401);
        register(map, CUSTOMER_LOGIN_WRONG_PASSWORD,
                "error.security.customer_login.wrong_password", Category.AUTHENTICATION, 401);
        register(map, PASSWORD_RESET_INVALID,
                "security.password.reset.invalid", Category.AUTHENTICATION, 401);
        register(map, PASSWORD_RESET_USED,
                "security.password.reset.used", Category.AUTHENTICATION, 409);
        register(map, SECURITY_ACCESS_DENIED, "error.access.denied", Category.AUTHORIZATION, 403);
        register(map, RESOURCE_NOT_FOUND, "error.resource.not_found", Category.NOT_FOUND, 404);
        register(
                map,
                NOT_FOUND_OR_ACCESS_DENIED,
                "error.not_found_or_access_denied",
                Category.NOT_FOUND,
                404);
        register(map, RESOURCE_CONFLICT, "error.resource.conflict", Category.CONFLICT, 409);
        register(
                map,
                BUSINESS_RULE_VIOLATION,
                "error.business.rule_violation",
                Category.BUSINESS_RULE,
                422);
        register(
                map,
                DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE,
                "business.delivery.not_available",
                Category.BUSINESS_RULE,
                422);
        register(map, INTEGRATION_ERROR, "error.integration.error", Category.INTEGRATION, 502);
        register(map, UPLOAD_FAILED, "error.upload.failed", Category.UPLOAD, 400);
        register(map, RATE_LIMIT_EXCEEDED, "error.rate_limit.exceeded", Category.RATE_LIMIT, 429);
        register(map, INTERNAL_ERROR, "error.internal", Category.INTERNAL, 500);
        return Collections.unmodifiableMap(map);
    }

    private static void register(
            Map<String, Definition> map,
            String code,
            String messageKey,
            Category category,
            int suggestedHttpStatus) {
        map.put(code, new Definition(code, messageKey, category, suggestedHttpStatus));
    }

    private record Definition(
            String code, String messageKey, Category category, int suggestedHttpStatus) {
    }
}
