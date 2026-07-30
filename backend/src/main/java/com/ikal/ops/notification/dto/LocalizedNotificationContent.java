package com.ikal.ops.notification.dto;

import java.util.Objects;

public record LocalizedNotificationContent(String locale, String title, String message) {
    public LocalizedNotificationContent {
        Objects.requireNonNull(locale, "locale is required");
        Objects.requireNonNull(title, "title is required");
        Objects.requireNonNull(message, "message is required");
    }
}
