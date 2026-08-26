package com.ikal.ops.customer.dto;

public record CustomerNotificationPreferencesResponse(
        boolean notificationsEnabled,
        String preferredLocale) {
}
