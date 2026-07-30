package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos;
import com.ikal.ops.notification.service.DefaultLocalizedNotificationRenderer;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class NotificationTemplateBilingualContentContractTest {
    private static final Map<String, String> COLUMNS = Map.of(
            "titleEn", "title_en", "titleAr", "title_ar",
            "bodyEn", "body_en", "bodyAr", "body_ar");

    @Test
    void templateMapsTitlesAndBodiesToExplicitRequiredLanguageColumns() throws Exception {
        for (Map.Entry<String, String> mapping : COLUMNS.entrySet()) {
            Field field = NotificationTemplate.class.getDeclaredField(mapping.getKey());
            Column column = field.getAnnotation(Column.class);
            assertThat(column).as(mapping.getKey()).isNotNull();
            assertThat(column.name()).isEqualTo(mapping.getValue());
            assertThat(column.nullable()).isFalse();
            if (mapping.getKey().startsWith("title")) assertThat(column.length()).isEqualTo(255);
            else assertThat(column.columnDefinition()).isEqualTo("TEXT");
        }
    }

    @Test
    void schemaCreatesAndConstrainsAllFourLanguageColumns() throws Exception {
        String migration = migration("V123__create_notification_templates.sql");

        assertThat(migration).contains("title_en VARCHAR(255) NOT NULL",
                "title_ar VARCHAR(255) NOT NULL", "body_en TEXT NOT NULL",
                "body_ar TEXT NOT NULL");
        COLUMNS.values().forEach(column -> assertThat(migration)
                .contains("ck_notification_templates_" + column + "_not_blank"));
    }

    @Test
    void createUpdateAndResponseContractsKeepAllBilingualContent() {
        assertAllFields(NotificationTemplateManagementDtos.CreateRequest.class);
        assertAllFields(NotificationTemplateManagementDtos.UpdateRequest.class);
        assertAllFields(NotificationTemplateManagementDtos.Response.class);
    }

    @Test
    void rendererSelectsAndInterpolatesEnglishAndArabicContentIndependently() {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY",
                "Order {{number}} is ready", "الطلب {{number}} جاهز",
                "Collect order {{number}}", "استلم الطلب {{number}}",
                NotificationChannel.IN_APP);
        DefaultLocalizedNotificationRenderer renderer = new DefaultLocalizedNotificationRenderer();

        var english = renderer.render(template, "en", Map.of("number", "42"));
        var arabic = renderer.render(template, "ar", Map.of("number", "٤٢"));

        assertThat(english.title()).isEqualTo("Order 42 is ready");
        assertThat(english.message()).isEqualTo("Collect order 42");
        assertThat(arabic.title()).isEqualTo("الطلب ٤٢ جاهز");
        assertThat(arabic.message()).isEqualTo("استلم الطلب ٤٢");
    }

    @Test
    void templateRequiresEveryLanguageField() {
        assertThatThrownBy(() -> template(" ", "عنوان", "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleEn is required");
        assertThatThrownBy(() -> template("Title", " ", "Body", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("titleAr is required");
        assertThatThrownBy(() -> template("Title", "عنوان", " ", "النص"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("bodyEn is required");
        assertThatThrownBy(() -> template("Title", "عنوان", "Body", " "))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("bodyAr is required");
    }

    @Test
    void operationalSeedTemplatesSupplyBothLanguages() throws Exception {
        for (String migration : new String[] {
                "V124__seed_order_status_notification_templates.sql",
                "V125__seed_complaint_reply_notification_template.sql",
                "V126__seed_job_application_status_notification_templates.sql"}) {
            assertThat(migration(migration)).as(migration)
                    .contains("title_en", "title_ar", "body_en", "body_ar");
        }
    }

    private static NotificationTemplate template(
            String titleEn, String titleAr, String bodyEn, String bodyAr) {
        return new NotificationTemplate("TEST_TEMPLATE", titleEn, titleAr,
                bodyEn, bodyAr, NotificationChannel.IN_APP);
    }

    private static void assertAllFields(Class<?> type) {
        assertThat(Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()))
                .as(type.getSimpleName())
                .contains("titleEn", "titleAr", "bodyEn", "bodyAr");
    }

    private static String migration(String filename) throws Exception {
        return Files.readString(Path.of("src", "main", "resources", "db", "migration", filename));
    }
}
