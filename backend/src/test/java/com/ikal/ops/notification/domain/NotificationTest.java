package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationTest {

    @Test
    void createsUnreadBilingualNotificationForOneRecipient() {
        UUID recipientId = UUID.randomUUID();
        Notification notification = new Notification(recipientId, NotificationType.ORDER,
                " Order ready ", " طلبك جاهز ",
                " Your order is ready for pickup. ", " طلبك جاهز للاستلام. ");

        assertThat(notification.getRecipientUserId()).isEqualTo(recipientId);
        assertThat(notification.belongsToRecipient(recipientId)).isTrue();
        assertThat(notification.belongsToRecipient(UUID.randomUUID())).isFalse();
        assertThat(notification.belongsToRecipient(null)).isFalse();
        assertThat(notification.getType()).isEqualTo(NotificationType.ORDER);
        assertThat(notification.getTitleEn()).isEqualTo("Order ready");
        assertThat(notification.getTitleAr()).isEqualTo("طلبك جاهز");
        assertThat(notification.getMessageEn()).isEqualTo("Your order is ready for pickup.");
        assertThat(notification.getMessageAr()).isEqualTo("طلبك جاهز للاستلام.");
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(notification.getReadAt()).isNull();
    }

    @Test
    void marksNotificationReadOnceAndPreservesFirstReadTimestamp() {
        Notification notification = notification();
        Instant firstRead = Instant.parse("2026-07-14T12:00:00Z");

        notification.markRead(firstRead);
        notification.markRead(firstRead.plusSeconds(60));

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.READ);
        assertThat(notification.getReadAt()).isEqualTo(firstRead);
    }

    @Test
    void rejectsReadTimestampBeforeCreationWithoutPartialTransition() throws Exception {
        Notification notification = notification();
        Instant createdAt = Instant.parse("2026-07-14T12:00:00Z");
        Field field = BaseEntity.class.getDeclaredField("createdAt");
        field.setAccessible(true);
        field.set(notification, createdAt);

        assertThatThrownBy(() -> notification.markRead(createdAt.minusSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("readAt cannot be before createdAt");
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
        assertThat(notification.getReadAt()).isNull();
    }

    @Test
    void validatesRequiredSafeBilingualContent() {
        UUID recipient = UUID.randomUUID();
        assertThatThrownBy(() -> new Notification(null, NotificationType.SYSTEM,
                "Title", "عنوان", "Message", "رسالة"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("recipientUserId is required");
        assertThatThrownBy(() -> new Notification(recipient, null,
                "Title", "عنوان", "Message", "رسالة"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("type is required");
        assertThatThrownBy(() -> new Notification(recipient, NotificationType.SYSTEM,
                " ", "عنوان", "Message", "رسالة"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleEn is required");
        assertThatThrownBy(() -> new Notification(recipient, NotificationType.SYSTEM,
                "Title", "عنوان", "<script>alert(1)</script>", "رسالة"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("messageEn is invalid");
        assertThatThrownBy(() -> notification().markRead(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("occurredAt is required");
    }

    @Test
    void mapsSkbFieldsAndEnumsToNotificationsTable() throws Exception {
        assertThat(Notification.class.getAnnotation(Table.class).name())
                .isEqualTo("notifications");
        assertColumn("recipientUserId", "recipient_user_id", false, true);
        assertColumn("titleEn", "title_en", false, true);
        assertColumn("titleAr", "title_ar", false, true);
        assertColumn("messageEn", "message_en", false, true);
        assertColumn("messageAr", "message_ar", false, true);
        assertColumn("readAt", "read_at", true, false);
        assertThat(Notification.class.getDeclaredField("type").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
        assertThat(Notification.class.getDeclaredField("status").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static void assertColumn(String fieldName, String columnName,
            boolean nullable, boolean immutable) throws Exception {
        Column column = Notification.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.updatable()).isEqualTo(!immutable);
    }

    private static Notification notification() {
        return new Notification(UUID.randomUUID(), NotificationType.SYSTEM,
                "System notice", "إشعار النظام", "Message", "رسالة");
    }
}
