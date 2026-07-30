package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.notification.repository.NotificationRepository;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationStatusTest {

    @Test
    void supportsUnreadAndReadStatusesOnly() {
        assertThat(Arrays.asList(NotificationStatus.values())).containsExactly(
                NotificationStatus.UNREAD,
                NotificationStatus.READ);
    }

    @Test
    void newNotificationStartsUnreadWithoutReadTimestamp() {
        Notification notification = notification();

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(notification.getReadAt()).isNull();
    }

    @Test
    void markReadTransitionsAtomicallyAndIsIdempotent() {
        Notification notification = notification();
        Instant firstRead = Instant.parse("2026-07-14T12:00:00Z");

        notification.markRead(firstRead);
        notification.markRead(firstRead.plusSeconds(30));

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.READ);
        assertThat(notification.getReadAt()).isEqualTo(firstRead);
    }

    @Test
    void invalidReadTimeDoesNotPartiallyChangeStatus() throws Exception {
        Notification notification = notification();
        Instant createdAt = Instant.parse("2026-07-14T12:00:00Z");
        Field field = BaseEntity.class.getDeclaredField("createdAt");
        field.setAccessible(true);
        field.set(notification, createdAt);

        assertThatThrownBy(() -> notification.markRead(createdAt.minusNanos(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("readAt cannot be before createdAt");
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(notification.getReadAt()).isNull();
    }

    @Test
    void mapsStatusAsRequiredMutableStringEnum() throws Exception {
        Field field = Notification.class.getDeclaredField("status");
        Column column = field.getAnnotation(Column.class);
        Enumerated enumerated = field.getAnnotation(Enumerated.class);

        assertThat(field.getType()).isEqualTo(NotificationStatus.class);
        assertThat(column.name()).isEqualTo("status");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isTrue();
        assertThat(column.length()).isEqualTo(20);
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    @Test
    void repositorySupportsRecipientUnreadCounting() throws Exception {
        var method = NotificationRepository.class.getMethod(
                "countByRecipientUserIdAndStatusAndDeletedAtIsNull",
                UUID.class, NotificationStatus.class);

        assertThat(method.getReturnType()).isEqualTo(long.class);
        assertThat(method.getParameterTypes()).containsExactly(
                UUID.class, NotificationStatus.class);
    }

    @Test
    void schemaEnforcesValidStatusAndReadTimestampPair() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("status VARCHAR(20) NOT NULL DEFAULT 'UNREAD'")
                .contains("ck_notifications_status_valid")
                .contains("status IN ('UNREAD', 'READ')")
                .contains("ck_notifications_read_state")
                .contains("status = 'UNREAD' AND read_at IS NULL")
                .contains("status = 'READ' AND read_at IS NOT NULL")
                .contains("read_at >= created_at");
    }

    private static Notification notification() {
        return new Notification(UUID.randomUUID(), NotificationType.SYSTEM,
                "System notice", "إشعار النظام", "Message", "رسالة");
    }
}
