package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationReadAtTest {

    @Test
    void unreadNotificationHasNoReadAt() {
        Notification notification = notification();

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(notification.getReadAt()).isNull();
    }

    @Test
    void markReadSetsStatusAndReadAtTogether() throws Exception {
        Instant createdAt = Instant.parse("2026-07-14T11:59:00Z");
        Instant readAt = Instant.parse("2026-07-14T12:00:00Z");
        Notification notification = persistedNotification(createdAt);

        notification.markRead(readAt);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.READ);
        assertThat(notification.getReadAt()).isEqualTo(readAt);
        assertThat(notification.getReadAt()).isAfterOrEqualTo(notification.getCreatedAt());
    }

    @Test
    void duplicateReadPreservesTheOriginalReadAt() throws Exception {
        Notification notification = persistedNotification(
                Instant.parse("2026-07-14T11:00:00Z"));
        Instant firstReadAt = Instant.parse("2026-07-14T12:00:00Z");

        notification.markRead(firstReadAt);
        notification.markRead(firstReadAt.plusSeconds(300));

        assertThat(notification.getReadAt()).isEqualTo(firstReadAt);
    }

    @Test
    void rejectsMissingOrPreCreationReadAtWithoutPartialMutation() throws Exception {
        Instant createdAt = Instant.parse("2026-07-14T12:00:00Z");
        Notification notification = persistedNotification(createdAt);

        assertThatThrownBy(() -> notification.markRead(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("occurredAt is required");
        assertThatThrownBy(() -> notification.markRead(createdAt.minusNanos(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("readAt cannot be before createdAt");
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(notification.getReadAt()).isNull();
    }

    @Test
    void mapsReadAtAsNullableMutableInstant() throws Exception {
        Field field = Notification.class.getDeclaredField("readAt");
        Column column = field.getAnnotation(Column.class);

        assertThat(field.getType()).isEqualTo(Instant.class);
        assertThat(column.name()).isEqualTo("read_at");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isTrue();
    }

    @Test
    void schemaEnforcesReadAtStatusAndCreationTimeConsistency() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("read_at TIMESTAMPTZ")
                .contains("ck_notifications_read_state")
                .contains("status = 'UNREAD' AND read_at IS NULL")
                .contains("status = 'READ' AND read_at IS NOT NULL AND read_at >= created_at");
    }

    private static Notification persistedNotification(Instant createdAt) throws Exception {
        Notification notification = notification();
        Field field = BaseEntity.class.getDeclaredField("createdAt");
        field.setAccessible(true);
        field.set(notification, createdAt);
        return notification;
    }

    private static Notification notification() {
        return new Notification(UUID.randomUUID(), NotificationType.SYSTEM,
                "System notice", "إشعار النظام", "Message", "رسالة");
    }
}
