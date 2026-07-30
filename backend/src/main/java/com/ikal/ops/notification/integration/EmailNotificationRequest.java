package com.ikal.ops.notification.integration;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Provider-neutral email delivery request; contains no credentials or provider secrets. */
public record EmailNotificationRequest(
        UUID notificationId,
        UUID recipientUserId,
        String destination,
        String subject,
        String body) {
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?(?:\\.[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?)+$",
            Pattern.CASE_INSENSITIVE);

    public EmailNotificationRequest {
        Objects.requireNonNull(notificationId, "notificationId is required");
        // Nullable for external recipients such as job applicants who have no AppUser identity.
        destination = requireDestination(destination);
        subject = requireText(subject, "subject", 255);
        body = requireText(body, "body", 10000);
    }

    private static String requireDestination(String value) {
        String normalized = requireText(value, "destination", 320).toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(normalized).matches()) {
            throw new IllegalArgumentException("destination is invalid");
        }
        return normalized;
    }

    private static String requireText(String value, String field, int maximumLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength
                || normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
