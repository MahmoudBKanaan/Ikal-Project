package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationTypeTest {

    @Test
    void supportsStableNotificationBusinessCategories() {
        assertThat(Arrays.asList(NotificationType.values())).containsExactly(
                NotificationType.ORDER,
                NotificationType.PAYMENT,
                NotificationType.COMPLAINT,
                NotificationType.SECURITY,
                NotificationType.MARKETING,
                NotificationType.SYSTEM);
    }

    @Test
    void notificationRequiresAndRetainsItsType() {
        for (NotificationType type : NotificationType.values()) {
            Notification notification = notification(type);
            assertThat(notification.getType()).isEqualTo(type);
        }

        assertThatThrownBy(() -> notification(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type is required");
    }

    @Test
    void mapsTypeAsRequiredImmutableStringEnum() throws Exception {
        var field = Notification.class.getDeclaredField("type");
        Column column = field.getAnnotation(Column.class);
        Enumerated enumerated = field.getAnnotation(Enumerated.class);

        assertThat(field.getType()).isEqualTo(NotificationType.class);
        assertThat(column.name()).isEqualTo("type");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(50);
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    @Test
    void schemaConstraintMatchesEverySupportedType() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration).contains("ck_notifications_type_valid");
        for (NotificationType type : NotificationType.values()) {
            assertThat(migration).contains("'" + type.name() + "'");
        }
    }

    private static Notification notification(NotificationType type) {
        return new Notification(UUID.randomUUID(), type,
                "Notification", "إشعار", "Message", "رسالة");
    }
}
