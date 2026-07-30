package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.notification.command.CreateInAppNotificationCommand;
import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationStatus;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.repository.NotificationRepository;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultInAppNotificationCreationServiceTest {
    @Mock private AppUserRepository appUsers;
    @Mock private NotificationRepository notifications;

    @Test
    void createsUnreadBilingualInboxNotificationForActiveRecipient() {
        UUID companyId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        AppUser recipient = new AppUser(companyId, "recipient@example.com", "Recipient");
        setId(recipient, recipientId);
        when(appUsers.findById(recipientId)).thenReturn(Optional.of(recipient));
        when(notifications.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification created = service().create(command(recipientId), actorId);

        assertThat(created.getRecipientUserId()).isEqualTo(recipientId);
        assertThat(created.getType()).isEqualTo(NotificationType.ORDER);
        assertThat(created.getTitleEn()).isEqualTo("Order ready");
        assertThat(created.getTitleAr()).isEqualTo("الطلب جاهز");
        assertThat(created.getMessageEn()).isEqualTo("Your order is ready.");
        assertThat(created.getMessageAr()).isEqualTo("طلبك جاهز.");
        assertThat(created.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(created.getReadAt()).isNull();
        assertThat(created.getCreatedBy()).isEqualTo(actorId);
        assertThat(created.getCreatedAt()).isNotNull();
        verify(notifications).save(created);
    }

    @Test
    void permitsTrustedSystemCreationWithoutActor() {
        UUID recipientId = UUID.randomUUID();
        AppUser recipient = new AppUser(UUID.randomUUID(), "recipient@example.com", "Recipient");
        setId(recipient, recipientId);
        when(appUsers.findById(recipientId)).thenReturn(Optional.of(recipient));
        when(notifications.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Notification created = service().create(command(recipientId), null);

        assertThat(created.getCreatedAt()).isNotNull();
        assertThat(created.getCreatedBy()).isNull();
    }

    @Test
    void rejectsMissingDeletedOrUnknownRecipientBeforePersistence() {
        UUID missingId = UUID.randomUUID();
        when(appUsers.findById(missingId)).thenReturn(Optional.empty());
        assertUnavailable(() -> service().create(command(missingId), UUID.randomUUID()));

        UUID deletedId = UUID.randomUUID();
        AppUser deleted = new AppUser(UUID.randomUUID(), "deleted@example.com", "Deleted");
        setId(deleted, deletedId);
        deleted.markDeleted(UUID.randomUUID());
        when(appUsers.findById(deletedId)).thenReturn(Optional.of(deleted));
        assertUnavailable(() -> service().create(command(deletedId), UUID.randomUUID()));

        verify(notifications, never()).save(any());
    }

    @Test
    void validatesCommandBeforeCollaboratorUse() {
        assertThatThrownBy(() -> service().create(null, UUID.randomUUID()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("command is required");
        assertThatThrownBy(() -> service().create(command(null), UUID.randomUUID()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("recipientUserId is required");
        verify(appUsers, never()).findById(any());
        verify(notifications, never()).save(any());
    }

    private DefaultInAppNotificationCreationService service() {
        return new DefaultInAppNotificationCreationService(appUsers, notifications);
    }

    private static CreateInAppNotificationCommand command(UUID recipientId) {
        return new CreateInAppNotificationCommand(recipientId, NotificationType.ORDER,
                "Order ready", "الطلب جاهز", "Your order is ready.", "طلبك جاهز.");
    }

    private static void assertUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
    }

    private static void setId(AppUser user, UUID id) {
        try {
            var field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
