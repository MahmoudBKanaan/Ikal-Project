package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.PrePersist;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationCreatedAtTest {

    @Test
    void persistenceLifecycleInitializesCreatedAtAndUpdatedAt() throws Exception {
        Notification notification = notification();
        Instant before = Instant.now();

        Method prePersist = BaseEntity.class.getDeclaredMethod("prePersist");
        prePersist.setAccessible(true);
        prePersist.invoke(notification);

        assertThat(notification.getCreatedAt()).isBetween(before, Instant.now());
        assertThat(notification.getUpdatedAt()).isEqualTo(notification.getCreatedAt());
    }

    @Test
    void auditedCreationInitializesNotificationCreationTimeAndActor() {
        Notification notification = notification();
        UUID actorId = UUID.randomUUID();
        Instant before = Instant.now();

        notification.markCreated(actorId);

        assertThat(notification.getCreatedAt()).isBetween(before, Instant.now());
        assertThat(notification.getCreatedBy()).isEqualTo(actorId);
        assertThat(notification.getUpdatedAt()).isEqualTo(notification.getCreatedAt());
        assertThat(notification.getUpdatedBy()).isEqualTo(actorId);
    }

    @Test
    void inheritedCreatedAtMappingIsRequiredAndImmutable() throws Exception {
        var field = BaseEntity.class.getDeclaredField("createdAt");
        Column column = field.getAnnotation(Column.class);

        assertThat(Notification.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(field.getType()).isEqualTo(Instant.class);
        assertThat(column.name()).isEqualTo("created_at");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(BaseEntity.class.getDeclaredMethod("prePersist")
                .getAnnotation(PrePersist.class)).isNotNull();
    }

    @Test
    void schemaProvidesRequiredCreationTimestampAndOrderingIndex() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("created_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("updated_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("updated_at >= created_at")
                .contains("recipient_user_id, created_at DESC");
    }

    private static Notification notification() {
        return new Notification(UUID.randomUUID(), NotificationType.SYSTEM,
                "System notice", "إشعار النظام", "Message", "رسالة");
    }
}
