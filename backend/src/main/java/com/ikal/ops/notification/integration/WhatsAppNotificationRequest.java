package com.ikal.ops.notification.integration;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Provider-neutral WhatsApp request; provider template IDs and secrets stay in the adapter. */
public record WhatsAppNotificationRequest(
        UUID messageId,
        UUID recipientReferenceId,
        String destination,
        String templateCode,
        String locale,
        String message) {
    private static final Pattern E164 = Pattern.compile("^\\+[1-9][0-9]{7,14}$");
    private static final Pattern TEMPLATE_CODE = Pattern.compile("[A-Z][A-Z0-9_]{0,99}");

    public WhatsAppNotificationRequest {
        Objects.requireNonNull(messageId, "messageId is required");
        Objects.requireNonNull(recipientReferenceId, "recipientReferenceId is required");
        destination = requireDestination(destination);
        templateCode = requireTemplateCode(templateCode);
        locale = requireLocale(locale);
        message = requireMessage(message);
    }

    private static String requireDestination(String value) {
        String normalized = requireText(value, "destination", 16);
        if (!E164.matcher(normalized).matches()) {
            throw new IllegalArgumentException("destination is invalid");
        }
        return normalized;
    }

    private static String requireTemplateCode(String value) {
        String normalized = requireText(value, "templateCode", 100)
                .toUpperCase(Locale.ROOT);
        if (!TEMPLATE_CODE.matcher(normalized).matches()) {
            throw new IllegalArgumentException("templateCode is invalid");
        }
        return normalized;
    }

    private static String requireLocale(String value) {
        String normalized = requireText(value, "locale", 2).toLowerCase(Locale.ROOT);
        if (!normalized.equals("en") && !normalized.equals("ar")) {
            throw new IllegalArgumentException("locale is invalid");
        }
        return normalized;
    }

    private static String requireMessage(String value) {
        String normalized = requireText(value, "message", 4096);
        if (normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("message is invalid");
        }
        return normalized;
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
