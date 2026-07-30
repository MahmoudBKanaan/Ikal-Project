package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationBilingualTitleTest {

    @Test
    void trimsAndPreservesIndependentEnglishAndArabicTitles() {
        Notification notification = notification(" Order ready 🎉 ", " طلبك جاهز 🎉 ");

        assertThat(notification.getTitleEn()).isEqualTo("Order ready 🎉");
        assertThat(notification.getTitleAr()).isEqualTo("طلبك جاهز 🎉");
        assertThat(notification.getTitleEn()).isNotEqualTo(notification.getTitleAr());
    }

    @Test
    void requiresBothLocalizedTitles() {
        assertInvalidTitle(null, "عنوان", "titleEn is required");
        assertInvalidTitle(" ", "عنوان", "titleEn is required");
        assertInvalidTitle("Title", null, "titleAr is required");
        assertInvalidTitle("Title", " ", "titleAr is required");
    }

    @Test
    void rejectsOverlongControlAndDangerousTitleContent() {
        assertInvalidTitle("x".repeat(256), "عنوان", "titleEn is invalid");
        assertInvalidTitle("Title", "ع".repeat(256), "titleAr is invalid");
        assertInvalidTitle("Bad\u0000Title", "عنوان", "titleEn is invalid");
        assertInvalidTitle("<script>alert(1)</script>", "عنوان", "titleEn is invalid");
        assertInvalidTitle("Title", "<img src=x onerror=alert(1)>", "titleAr is invalid");
    }

    @Test
    void mapsBothTitlesAsRequiredImmutableUtf8CapableColumns() throws Exception {
        assertTitleColumn("titleEn", "title_en");
        assertTitleColumn("titleAr", "title_ar");
    }

    @Test
    void schemaRequiresAndConstrainsBothTitles() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("ck_notifications_title_en_not_blank")
                .contains("ck_notifications_title_ar_not_blank");
    }

    private static void assertTitleColumn(String fieldName, String columnName) throws Exception {
        Column column = Notification.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(Notification.class.getDeclaredField(fieldName).getType())
                .isEqualTo(String.class);
    }

    private static void assertInvalidTitle(String titleEn, String titleAr, String message) {
        assertThatThrownBy(() -> notification(titleEn, titleAr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static Notification notification(String titleEn, String titleAr) {
        return new Notification(UUID.randomUUID(), NotificationType.ORDER,
                titleEn, titleAr, "Your order is ready.", "طلبك جاهز.");
    }
}
