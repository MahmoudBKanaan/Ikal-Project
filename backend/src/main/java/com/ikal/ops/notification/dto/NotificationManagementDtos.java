package com.ikal.ops.notification.dto;

import com.ikal.ops.notification.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NotificationManagementDtos {
    private NotificationManagementDtos() {}

    public record PreviewRequest(
            @NotBlank @Pattern(regexp = "(?i)ar|en") String locale,
            Map<String, String> variables) {}

    public record PreviewResponse(String locale, String title, String body) {
        public static PreviewResponse from(LocalizedNotificationContent value) {
            return new PreviewResponse(value.locale(), value.title(), value.message());
        }
    }

    public record SendRequest(
            @NotNull UUID templateId,
            @NotNull UUID recipientUserId,
            @NotNull NotificationType type,
            @NotBlank @Pattern(regexp = "(?i)ar|en") String locale,
            Map<String, String> variables) {}

    public record NotificationResponse(
            UUID id,
            UUID inboxNotificationId,
            UUID templateId,
            String templateCode,
            UUID recipientUserId,
            NotificationType type,
            NotificationChannel channel,
            String locale,
            String title,
            String body,
            NotificationDispatchStatus status,
            int attemptCount,
            List<String> allowedActions,
            String lastError,
            Instant sentAt,
            Instant createdAt) {}

    public record DeliveryAttemptResponse(
            UUID id,
            int attemptNumber,
            NotificationChannel channel,
            String provider,
            String destinationMasked,
            NotificationDeliveryStatus status,
            String externalId,
            String lastError,
            Instant attemptedAt) {
        public static DeliveryAttemptResponse from(NotificationDeliveryAttempt value) {
            return new DeliveryAttemptResponse(value.getId(), value.getAttemptNumber(),
                    value.getChannel(), value.getProvider(), value.getDestinationMasked(),
                    value.getStatus(), value.getExternalId(), value.getLastError(),
                    value.getAttemptedAt());
        }
    }
}
