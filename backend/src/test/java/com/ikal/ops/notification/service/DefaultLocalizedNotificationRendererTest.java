package com.ikal.ops.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.dto.LocalizedNotificationContent;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DefaultLocalizedNotificationRendererTest {

    @Test
    void rendersEnglishTitleAndMessageWithLiteralSafeSubstitution() {
        LocalizedNotificationContent result = renderer().render(template(), " EN ", Map.of(
                "customerName", "A$li\\Customer",
                "orderNumber", "IK-123"));

        assertThat(result.locale()).isEqualTo("en");
        assertThat(result.title()).isEqualTo("Order IK-123 is ready");
        assertThat(result.message()).isEqualTo("Hello A$li\\Customer, order IK-123 is ready.");
    }

    @Test
    void rendersArabicTitleAndMessageWithUnicodeVariables() {
        LocalizedNotificationContent result = renderer().render(template(), "ar", Map.of(
                "customerName", "سارة",
                "orderNumber", "١٢٣"));

        assertThat(result.locale()).isEqualTo("ar");
        assertThat(result.title()).isEqualTo("الطلب ١٢٣ جاهز");
        assertThat(result.message()).isEqualTo("مرحباً سارة، الطلب ١٢٣ جاهز.");
    }

    @Test
    void rejectsMissingUnsafeOrNullVariables() {
        assertThatThrownBy(() -> renderer().render(
                template(), "en", Map.of("customerName", "Ali")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("missing notification variable: orderNumber");
        assertThatThrownBy(() -> renderer().render(template(), "en", Map.of(
                "customerName", "<script>alert(1)</script>", "orderNumber", "123")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("notification variable is invalid: customerName");
        Map<String, String> withNull = new HashMap<>();
        withNull.put("customerName", null);
        withNull.put("orderNumber", "123");
        assertThatThrownBy(() -> renderer().render(template(), "en", withNull))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsInactiveTemplateUnsupportedLocaleAndMalformedPlaceholder() {
        NotificationTemplate inactive = template();
        inactive.deactivate();
        assertThatThrownBy(() -> renderer().render(inactive, "en", Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("notification template is inactive");
        assertThatThrownBy(() -> renderer().render(template(), "fr", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("locale is invalid");
        NotificationTemplate malformed = new NotificationTemplate("MALFORMED",
                "Hello {{name", "مرحباً", "Message", "رسالة", NotificationChannel.IN_APP);
        assertThatThrownBy(() -> renderer().render(malformed, "en", Map.of("name", "Ali")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("notification template contains invalid placeholder");
    }

    @Test
    void rendersStaticTemplateWithNullVariablesAsEmptyMap() {
        NotificationTemplate staticTemplate = new NotificationTemplate("SYSTEM_NOTICE",
                "System notice", "إشعار النظام", "Maintenance tonight.", "صيانة الليلة.",
                NotificationChannel.IN_APP);

        assertThat(renderer().render(staticTemplate, "ar", null))
                .isEqualTo(new LocalizedNotificationContent(
                        "ar", "إشعار النظام", "صيانة الليلة."));
    }

    private DefaultLocalizedNotificationRenderer renderer() {
        return new DefaultLocalizedNotificationRenderer();
    }

    private static NotificationTemplate template() {
        return new NotificationTemplate("ORDER_READY",
                "Order {{orderNumber}} is ready", "الطلب {{orderNumber}} جاهز",
                "Hello {{customerName}}, order {{orderNumber}} is ready.",
                "مرحباً {{customerName}}، الطلب {{orderNumber}} جاهز.",
                NotificationChannel.IN_APP);
    }
}
