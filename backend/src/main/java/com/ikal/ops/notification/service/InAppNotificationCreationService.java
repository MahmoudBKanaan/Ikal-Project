package com.ikal.ops.notification.service;

import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.Notification;
import java.util.UUID;

public interface InAppNotificationCreationService {
    /** Actor may be null for a trusted system-generated notification. */
    Notification create(CreateInAppNotificationCommand command, UUID actorUserId);
}
