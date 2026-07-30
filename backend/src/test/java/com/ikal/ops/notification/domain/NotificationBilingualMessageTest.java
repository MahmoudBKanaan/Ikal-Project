package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationBilingualMessageTest {

    @Test
    void trimsAndPreservesIndependentEnglishAndArabicMessages() {
        Notification notification = notification(
                " Your order #123 is ready for pickup 🎉 ",
                " طلبك رقم ١٢٣ جاهز للاستلام 🎉 ");

        assertThat(notification.getMessageEn())
                .isEqualTo("Your order #123 is ready for pickup 🎉");
        assertThat(notification.getMessageAr())
                .isEqualTo("طلبك رقم ١٢٣ جاهز للاستلام 🎉");
        assertThat(notification.getMessageEn()).isNotEqualTo(notification.getMessageAr());
    }

    @Test
    void requiresBothLocalizedMessages() {
        assertInvalidMessage(null, "رسالة", "messageEn is required");
        assertInvalidMessage(" ", "رسالة", "messageEn is required");
        assertInvalidMessage("Message", null, "messageAr is required");
        assertInvalidMessage("Message", " ", "messageAr is required");
    }

    @Test
    void acceptsMaximumLengthAndRejectsOverflowControlAndDangerousContent() {
        Notification maximum = notification("x".repeat(4000), "ع".repeat(4000));
        assertThat(maximum.getMessageEn()).hasSize(4000);
        assertThat(maximum.getMessageAr()).hasSize(4000);

        assertInvalidMessage("x".repeat(4001), "رسالة", "messageEn is invalid");
        assertInvalidMessage("Message", "ع".repeat(4001), "messageAr is invalid");
        assertInvalidMessage("Bad\u0000Message", "رسالة", "messageEn is invalid");
        assertInvalidMessage("<script>alert(1)</script>", "رسالة", "messageEn is invalid");
        assertInvalidMessage("Message", "<img src=x onerror=alert(1)>",
                "messageAr is invalid");
    }

    @Test
    void mapsBothMessagesAsRequiredImmutableTextColumns() throws Exception {
        assertMessageColumn("messageEn", "message_en");
        assertMessageColumn("messageAr", "message_ar");
    }

    @Test
    void schemaRequiresAndConstrainsBothMessages() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("message_en TEXT NOT NULL")
                .contains("message_ar TEXT NOT NULL")
                .contains("ck_notifications_message_en_not_blank")
                .contains("ck_notifications_message_ar_not_blank");
    }

    private static void assertMessageColumn(String fieldName, String columnName) throws Exception {
        Column column = Notification.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("TEXT");
        assertThat(Notification.class.getDeclaredField(fieldName).getType())
                .isEqualTo(String.class);
    }

    private static void assertInvalidMessage(String messageEn, String messageAr, String error) {
        assertThatThrownBy(() -> notification(messageEn, messageAr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(error);
    }

    private static Notification notification(String messageEn, String messageAr) {
        return new Notification(UUID.randomUUID(), NotificationType.ORDER,
                "Order update", "تحديث الطلب", messageEn, messageAr);
    }
}
