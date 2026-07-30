package com.ikal.ops.notification.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationStatus;
import com.ikal.ops.notification.domain.NotificationType;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Customer-safe bilingual notification projection. */
public record CustomerNotificationSummary(
        UUID id,
        NotificationType type,
        String titleEn,
        String titleAr,
        String messageEn,
        String messageAr,
        NotificationStatus status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant createdAt,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant readAt) {

    public static CustomerNotificationSummary from(Notification notification) {
        Objects.requireNonNull(notification, "notification is required");
        return new CustomerNotificationSummary(
                notification.getId(),
                notification.getType(),
                notification.getTitleEn(),
                notification.getTitleAr(),
                notification.getMessageEn(),
                notification.getMessageAr(),
                notification.getStatus(),
                notification.getCreatedAt(),
                notification.getReadAt());
    }
}
