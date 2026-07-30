package com.ikal.ops.notification.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.repository.NotificationRepository;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates persisted inbox notifications without invoking any external delivery channel. */
@Service
public class DefaultInAppNotificationCreationService
        implements InAppNotificationCreationService {
    private final AppUserRepository appUserRepository;
    private final NotificationRepository notificationRepository;

    public DefaultInAppNotificationCreationService(
            AppUserRepository appUserRepository,
            NotificationRepository notificationRepository) {
        this.appUserRepository = Objects.requireNonNull(
                appUserRepository, "appUserRepository is required");
        this.notificationRepository = Objects.requireNonNull(
                notificationRepository, "notificationRepository is required");
    }

    @Override
    @Transactional
    public Notification create(CreateInAppNotificationCommand command, UUID actorUserId) {
        CreateInAppNotificationCommand required = Objects.requireNonNull(
                command, "command is required");
        UUID recipientUserId = Objects.requireNonNull(
                required.recipientUserId(), "recipientUserId is required");
        appUserRepository.findById(recipientUserId)
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("recipient user"));

        Notification notification = new Notification(recipientUserId, required.type(),
                required.titleEn(), required.titleAr(),
                required.messageEn(), required.messageAr());
        notification.markCreated(actorUserId);
        return notificationRepository.save(notification);
    }
}
