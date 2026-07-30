package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Signals an external integration / provider failure (SKB §15.4, §28).
 *
 * <p><strong>Add {@code IntegrationException}.</strong>
 *
 * <p>Thrown by the Integration module (and services that call external providers) when a provider is
 * unavailable or times out, a webhook signature is invalid or duplicated, or an outbox delivery is
 * scheduled for retry.
 *
 * <p>The stable API code is always {@link ErrorCodes#INTEGRATION_ERROR}; finer client copy uses
 * catalog message keys such as {@code integration.provider.unavailable}. Localized mapping is
 * handled by {@link IntegrationErrorLocalizer} / {@link GlobalExceptionHandler}.
 *
 * <p>Never put provider secrets, secret-manager/KMS references, raw webhook payloads, signatures,
 * internal account ids, SQL, or stack traces in the message exposed to clients. Localization uses
 * catalog keys only ({@link IntegrationErrorLocalizer}) — never raw {@code getMessage()} text that
 * may embed internal secret references.
 */
public class IntegrationException extends RuntimeException {

    private final String messageKey;
    private final IntegrationFailureReason reason;

    private IntegrationException(IntegrationFailureReason reason, String messageKey, String detail) {
        super(detail == null || detail.isBlank() ? defaultDetail(reason, messageKey) : detail);
        this.reason = reason;
        this.messageKey = normalizeMessageKey(messageKey);
    }

    /**
     * Generic integration failure (catalog key {@code error.integration.error}).
     */
    public static IntegrationException generic() {
        return new IntegrationException(IntegrationFailureReason.ERROR, null, null);
    }

    /**
     * Known integration failure reason mapped to a catalog key.
     */
    public static IntegrationException of(IntegrationFailureReason reason) {
        Objects.requireNonNull(reason, "reason is required");
        return new IntegrationException(reason, null, null);
    }

    /**
     * Explicit catalog message key (e.g. {@code integration.provider.timeout}).
     */
    public static IntegrationException forMessageKey(String messageKey) {
        Objects.requireNonNull(messageKey, "messageKey is required");
        return new IntegrationException(null, messageKey, null);
    }

    public static IntegrationException providerUnavailable() {
        return of(IntegrationFailureReason.PROVIDER_UNAVAILABLE);
    }

    public static IntegrationException providerTimeout() {
        return of(IntegrationFailureReason.PROVIDER_TIMEOUT);
    }

    public static IntegrationException webhookInvalidSignature() {
        return of(IntegrationFailureReason.WEBHOOK_INVALID_SIGNATURE);
    }

    public static IntegrationException webhookDuplicate() {
        return of(IntegrationFailureReason.WEBHOOK_DUPLICATE);
    }

    public static IntegrationException outboxRetryScheduled() {
        return of(IntegrationFailureReason.OUTBOX_RETRY_SCHEDULED);
    }

    public Optional<IntegrationFailureReason> reason() {
        return Optional.ofNullable(reason);
    }

    public Optional<String> messageKey() {
        return Optional.ofNullable(messageKey);
    }

    /**
     * Resolved catalog key for localization (explicit key, reason key, or generic integration key).
     */
    public String resolvedMessageKey() {
        if (messageKey != null) {
            return messageKey;
        }
        if (reason != null) {
            return reason.messageKey();
        }
        return ErrorCodes.messageKey(ErrorCodes.INTEGRATION_ERROR);
    }

    private static String defaultDetail(IntegrationFailureReason reason, String messageKey) {
        if (messageKey != null) {
            return messageKey;
        }
        if (reason != null) {
            return reason.messageKey();
        }
        return "integration.error";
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
     * Known integration failure modes with catalog keys (SKB §28).
     */
    public enum IntegrationFailureReason {
        ERROR(ErrorCodes.messageKey(ErrorCodes.INTEGRATION_ERROR)),
        PROVIDER_UNAVAILABLE(MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE),
        PROVIDER_TIMEOUT("integration.provider.timeout"),
        WEBHOOK_INVALID_SIGNATURE(MessageCatalog.INTEGRATION_WEBHOOK_INVALID_SIGNATURE),
        WEBHOOK_DUPLICATE("integration.webhook.duplicate"),
        OUTBOX_RETRY_SCHEDULED("integration.outbox.retry_scheduled");

        private final String messageKey;

        IntegrationFailureReason(String messageKey) {
            this.messageKey = messageKey;
        }

        public String messageKey() {
            return messageKey;
        }
    }
}
