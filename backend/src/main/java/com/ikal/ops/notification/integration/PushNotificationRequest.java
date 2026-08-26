package com.ikal.ops.notification.integration;

import java.util.Objects;
import java.util.Map;
import java.util.UUID;

/** Provider-neutral push request; the destination is ephemeral and is not persisted here. */
public record PushNotificationRequest(
        UUID notificationId,
        UUID recipientUserId,
        String destination,
        String title,
        String message,
        Map<String, String> data) {

    public PushNotificationRequest {
        Objects.requireNonNull(notificationId, "notificationId is required");
        Objects.requireNonNull(recipientUserId, "recipientUserId is required");
        destination = requireDestination(destination);
        title = requireText(title, "title", 255);
        message = requireText(message, "message", 4096);
        data = data == null ? Map.of() : Map.copyOf(data);
    }

    public PushNotificationRequest(UUID notificationId, UUID recipientUserId,
            String destination, String title, String message) {
        this(notificationId, recipientUserId, destination, title, message, Map.of());
    }

    private static String requireDestination(String value) {
        String normalized = requireText(value, "destination", 4096);
        if (normalized.codePoints().anyMatch(Character::isWhitespace)) {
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
