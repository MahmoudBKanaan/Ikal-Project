package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.notification.repository.NotificationRepository;
import jakarta.persistence.Column;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationRecipientUserIdTest {

    @Test
    void storesRequiredImmutableRecipientUserIdAndChecksOwnershipSafely() throws Exception {
        UUID recipientUserId = UUID.randomUUID();
        Notification notification = notification(recipientUserId);
        Column column = Notification.class.getDeclaredField("recipientUserId")
                .getAnnotation(Column.class);

        assertThat(notification.getRecipientUserId()).isEqualTo(recipientUserId);
        assertThat(notification.belongsToRecipient(recipientUserId)).isTrue();
        assertThat(notification.belongsToRecipient(UUID.randomUUID())).isFalse();
        assertThat(notification.belongsToRecipient(null)).isFalse();
        assertThat(column.name()).isEqualTo("recipient_user_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void rejectsNotificationWithoutRecipientBeforeAnyStateIsCreated() {
        assertThatThrownBy(() -> notification(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("recipientUserId is required");
    }

    @Test
    void repositoryReadsAreRecipientScopedAndExcludeSoftDeletedRows() throws Exception {
        Method detail = NotificationRepository.class.getMethod(
                "findByIdAndRecipientUserIdAndDeletedAtIsNull", UUID.class, UUID.class);
        Method list = NotificationRepository.class.getMethod(
                "findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class);

        assertThat(detail.getReturnType()).isEqualTo(Optional.class);
        assertThat(list.getReturnType()).isEqualTo(List.class);
        assertThat(detail.getName()).contains("RecipientUserId", "DeletedAtIsNull");
        assertThat(list.getName()).contains("RecipientUserId", "DeletedAtIsNull");
    }

    @Test
    void schemaEnforcesRecipientForeignKeyAndRecipientIndexes() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("recipient_user_id UUID NOT NULL REFERENCES app_users(id)")
                .contains("ix_notifications_recipient_created")
                .contains("ix_notifications_recipient_unread");
    }

    private static Notification notification(UUID recipientUserId) {
        return new Notification(recipientUserId, NotificationType.SYSTEM,
                "System notice", "إشعار النظام", "Message", "رسالة");
    }
}
