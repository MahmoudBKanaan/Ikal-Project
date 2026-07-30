package com.ikal.ops.notification.integration;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Provider-neutral SMS delivery request; contains no credentials or provider secrets. */
public record SmsNotificationRequest(
        UUID notificationId,
        UUID recipientUserId,
        String destination,
        String message) {
    private static final Pattern E164 = Pattern.compile("^\\+[1-9][0-9]{7,14}$");

    public SmsNotificationRequest {
        Objects.requireNonNull(notificationId, "notificationId is required");
        Objects.requireNonNull(recipientUserId, "recipientUserId is required");
        destination = requireDestination(destination);
        message = requireMessage(message);
    }

    private static String requireDestination(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("destination is required");
        }
        String normalized = value.trim();
        if (!E164.matcher(normalized).matches()) {
            throw new IllegalArgumentException("destination is invalid");
        }
        return normalized;
    }

    private static String requireMessage(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("message is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 1600
                || normalized.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("message is invalid");
        }
        return normalized;
    }
}
