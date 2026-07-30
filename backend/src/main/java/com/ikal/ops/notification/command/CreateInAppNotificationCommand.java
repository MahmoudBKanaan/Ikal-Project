package com.ikal.ops.notification.command;

import com.ikal.ops.notification.domain.NotificationType;
import java.util.UUID;

/** Internal command for creating one recipient-owned in-app notification. */
public record CreateInAppNotificationCommand(
        UUID recipientUserId,
        NotificationType type,
        String titleEn,
        String titleAr,
        String messageEn,
        String messageAr) {
}
