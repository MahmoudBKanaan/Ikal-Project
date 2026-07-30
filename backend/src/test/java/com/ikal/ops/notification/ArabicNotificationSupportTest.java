package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.NotificationType;
import com.ikal.ops.notification.dto.CustomerNotificationSummary;
import com.ikal.ops.notification.service.DefaultLocalizedNotificationRenderer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** UTF-8 and Arabic-content regressions required by SKB sections 8 and 26. */
@Tag("unit")
class ArabicNotificationSupportTest {

    @Test
    void preservesArabicDiacriticsNumeralsPunctuationAndEmojiAcrossNotificationProjection() {
        String titleAr = "تَحْدِيثُ الطَّلَبِ رقم ١٢٣ 🎉";
        String messageAr = "مرحبًا سارة، طلبك رقم ١٢٣ جاهز للاستلام — فرع الرِّياض.";
        Notification notification = new Notification(UUID.randomUUID(), NotificationType.ORDER,
                "Order 123 update", titleAr, "Order 123 is ready for pickup.", messageAr);

        CustomerNotificationSummary response = CustomerNotificationSummary.from(notification);

        assertThat(notification.getTitleAr()).isEqualTo(titleAr);
        assertThat(notification.getMessageAr()).isEqualTo(messageAr);
        assertThat(response.titleAr()).isEqualTo(titleAr);
        assertThat(response.messageAr()).isEqualTo(messageAr);
        assertThat(response.titleAr().codePoints().toArray()).contains(0x661, 0x662, 0x663);
    }

    @Test
    void rendersArabicTemplateAndUnicodeVariablesWithoutNormalizationOrDirectionLoss() {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_AR",
                "Order {{orderNumber}} is ready", "الطَّلَب {{orderNumber}} جاهز",
                "Hello {{customerName}}", "مرحبًا {{customerName}}، استلم من {{outletName}}.",
                NotificationChannel.IN_APP);

        var rendered = new DefaultLocalizedNotificationRenderer().render(template, " AR ", Map.of(
                "orderNumber", "١٢٣-أ",
                "customerName", "نُور الهُدى",
                "outletName", "فرع الرِّياض ٢"));

        assertThat(rendered.locale()).isEqualTo("ar");
        assertThat(rendered.title()).isEqualTo("الطَّلَب ١٢٣-أ جاهز");
        assertThat(rendered.message())
                .isEqualTo("مرحبًا نُور الهُدى، استلم من فرع الرِّياض ٢.");
    }

    @Test
    void notificationSeedMigrationsRemainValidUtf8AndContainArabicTemplates() throws Exception {
        assertArabicUtf8Seed("/db/migration/V124__seed_order_status_notification_templates.sql");
        assertArabicUtf8Seed("/db/migration/V125__seed_complaint_reply_notification_template.sql");
        assertArabicUtf8Seed("/db/migration/V126__seed_job_application_status_notification_templates.sql");
    }

    private static void assertArabicUtf8Seed(String resource) throws Exception {
        byte[] bytes;
        try (var stream = ArabicNotificationSupportTest.class.getResourceAsStream(resource)) {
            assertThat(stream).as(resource).isNotNull();
            bytes = stream.readAllBytes();
        }
        String sql = new String(bytes, StandardCharsets.UTF_8);

        assertThat(sql).doesNotContain("\uFFFD");
        assertThat(sql.codePoints().anyMatch(codePoint ->
                codePoint >= 0x0600 && codePoint <= 0x06FF)).isTrue();
        assertThat(StandardCharsets.UTF_8.newEncoder().canEncode(sql)).isTrue();
    }
}
