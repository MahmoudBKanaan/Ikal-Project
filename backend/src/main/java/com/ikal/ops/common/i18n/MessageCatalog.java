package com.ikal.ops.common.i18n;

import com.ikal.ops.common.api.ErrorCodes;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Expanded Arabic/English application message catalog keys (SKB §8.1, §8.4, §15.6).
 *
 * <p><strong>Expand Arabic and English message bundles.</strong>
 *
 * <p>Spring basename: {@code i18n/messages} → {@code messages_en.properties} /
 * {@code messages_ar.properties}. Both files must expose the same keys.
 *
 * <p>{@link #requiredKeys()} is the minimum expanded catalog that both bundles must contain
 * (ErrorCodes message keys plus security, upload, rate-limit, integration, domain, and validation
 * helpers). Domain modules may add further keys later while keeping AR/EN parity.
 */
public final class MessageCatalog {

    public static final String SPRING_BASENAME = "i18n/messages";

    public static final String BUNDLE_EN_RESOURCE = "i18n/messages_en.properties";
    public static final String BUNDLE_AR_RESOURCE = "i18n/messages_ar.properties";

    /** Minimum number of keys expected after the expanded catalog landing. */
    public static final int MIN_EXPANDED_KEY_COUNT = 80;

    // --- Field helpers ---
    public static final String ERROR_FIELD_REQUIRED = "error.field.required";
    public static final String ERROR_FIELD_INVALID = "error.field.invalid";
    public static final String ERROR_RETRY_LATER = "error.retry_later";

    // --- Security ---
    public static final String SECURITY_LOGIN_FAILED = "security.login.failed";
    public static final String SECURITY_MFA_REQUIRED = "security.mfa.required";
    public static final String SECURITY_OTP_INVALID = "security.otp.invalid";
    public static final String SECURITY_OTP_EXPIRED = "security.otp.expired";
    public static final String SECURITY_TOKEN_INVALID = "security.token.invalid";
    public static final String SECURITY_PERMISSION_DENIED = "security.permission.denied";
    public static final String SECURITY_SCOPE_DENIED = "security.scope.denied";

    // --- Upload ---
    public static final String UPLOAD_FILE_TOO_LARGE = "upload.file.too_large";
    public static final String UPLOAD_FILE_TYPE_NOT_ALLOWED = "upload.file.type_not_allowed";
    public static final String UPLOAD_FILE_SCAN_FAILED = "upload.file.scan_failed";

    // --- Rate limit ---
    public static final String RATE_LIMIT_LOGIN = "rate_limit.login";
    public static final String RATE_LIMIT_OTP = "rate_limit.otp";
    public static final String RATE_LIMIT_PUBLIC_FORM = "rate_limit.public_form";
    public static final String RATE_LIMIT_FILE_UPLOAD = "rate_limit.file_upload";

    // --- Integration ---
    public static final String INTEGRATION_PROVIDER_UNAVAILABLE = "integration.provider.unavailable";
    public static final String INTEGRATION_WEBHOOK_INVALID_SIGNATURE =
            "integration.webhook.invalid_signature";

    // --- Business ---
    public static final String BUSINESS_STATE_INVALID_TRANSITION = "business.state.invalid_transition";
    public static final String BUSINESS_PRICING_CLIENT_TOTAL_REJECTED =
            "business.pricing.client_total_rejected";

    // --- Validation helpers ---
    public static final String VALIDATION_REQUIRED = "validation.required";
    public static final String VALIDATION_EMAIL = "validation.email";
    public static final String VALIDATION_PHONE = "validation.phone";
    public static final String VALIDATION_DANGEROUS_HTML = "validation.dangerous_html";

    private MessageCatalog() {
    }

    /**
     * Keys that both English and Arabic application bundles must define after expansion.
     */
    public static Set<String> requiredKeys() {
        Set<String> keys = new LinkedHashSet<>();

        // All ErrorCodes message keys
        for (String code : ErrorCodes.standardCodes()) {
            keys.add(ErrorCodes.messageKey(code));
        }

        // Expanded groups
        Collections.addAll(
                keys,
                ERROR_FIELD_REQUIRED,
                ERROR_FIELD_INVALID,
                ERROR_RETRY_LATER,
                "error.field.too_long",
                "error.field.too_short",
                "error.details.see_field_errors",
                SECURITY_LOGIN_FAILED,
                "security.login.throttled",
                "security.account.disabled",
                "security.account.locked",
                SECURITY_MFA_REQUIRED,
                "security.mfa.invalid",
                SECURITY_OTP_INVALID,
                SECURITY_OTP_EXPIRED,
                "security.otp.throttled",
                "security.otp.sent",
                SECURITY_TOKEN_INVALID,
                "security.token.refresh_failed",
                "security.password.reset.requested",
                "security.password.reset.invalid",
                "security.password.reset.used",
                SECURITY_PERMISSION_DENIED,
                SECURITY_SCOPE_DENIED,
                "order.not_found_or_access_denied",
                "brand.not_found_or_access_denied",
                "user.not_found_or_access_denied",
                "role.not_found_or_access_denied",
                "legal_entity.not_found_or_access_denied",
                "outlet.not_found_or_access_denied",
                "kitchen.not_found_or_access_denied",
                "menu_item.not_found_or_access_denied",
                "customer.not_found_or_access_denied",
                "complaint.not_found_or_access_denied",
                "job_post.not_found_or_access_denied",
                "job_application.not_found_or_access_denied",
                "employee.not_found_or_access_denied",
                "file.not_found_or_access_denied",
                BUSINESS_STATE_INVALID_TRANSITION,
                "business.state.already_active",
                "business.state.already_inactive",
                "business.duplicate.code",
                "business.duplicate.email",
                "business.duplicate.phone",
                BUSINESS_PRICING_CLIENT_TOTAL_REJECTED,
                "business.order.item_unavailable",
                "business.order.empty",
                "business.payment.not_verified",
                "business.payment.already_captured",
                "business.refund.not_allowed",
                UPLOAD_FILE_TOO_LARGE,
                UPLOAD_FILE_TYPE_NOT_ALLOWED,
                "upload.file.extension_not_allowed",
                "upload.file.signature_mismatch",
                UPLOAD_FILE_SCAN_FAILED,
                "upload.file.scan_pending",
                "upload.file.name_invalid",
                "upload.file.storage_failed",
                "upload.file.download_denied",
                "upload.file.expired",
                "rate_limit.generic",
                RATE_LIMIT_LOGIN,
                RATE_LIMIT_OTP,
                RATE_LIMIT_PUBLIC_FORM,
                RATE_LIMIT_FILE_UPLOAD,
                "rate_limit.password_reset",
                INTEGRATION_PROVIDER_UNAVAILABLE,
                "integration.provider.timeout",
                INTEGRATION_WEBHOOK_INVALID_SIGNATURE,
                "integration.webhook.duplicate",
                "integration.outbox.retry_scheduled",
                VALIDATION_REQUIRED,
                VALIDATION_EMAIL,
                VALIDATION_PHONE,
                "validation.uuid",
                "validation.no_control_characters",
                "validation.arabic_safe_text",
                "validation.code_point_length",
                VALIDATION_DANGEROUS_HTML,
                "validation.date.range",
                "validation.currency",
                "validation.positive",
                "validation.non_negative",
                "request.page.invalid",
                "request.size.invalid",
                "request.body.too_large",
                "common.operation.not_supported",
                "common.service.unavailable");

        return Collections.unmodifiableSet(keys);
    }

    /**
     * Key prefixes that must appear in the expanded catalog (for architecture tests).
     */
    public static Set<String> requiredPrefixes() {
        return Set.of(
                "error.",
                "security.",
                "upload.",
                "rate_limit.",
                "integration.",
                "business.",
                "validation.",
                "request.",
                "common.",
                "order.",
                "brand.",
                "user.");
    }
}
