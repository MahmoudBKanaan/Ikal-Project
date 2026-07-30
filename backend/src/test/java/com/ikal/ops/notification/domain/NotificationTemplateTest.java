package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationTemplateTest {

    @Test
    void createsActiveNormalizedBilingualTemplate() {
        NotificationTemplate template = new NotificationTemplate(" order_ready ",
                " Order ready ", " الطلب جاهز ",
                " Hello {{customerName}}, your order is ready. ",
                " مرحباً {{customerName}}، طلبك جاهز. ", NotificationChannel.IN_APP);

        assertThat(template.getCode()).isEqualTo("ORDER_READY");
        assertThat(template.getTitleEn()).isEqualTo("Order ready");
        assertThat(template.getTitleAr()).isEqualTo("الطلب جاهز");
        assertThat(template.getBodyEn())
                .isEqualTo("Hello {{customerName}}, your order is ready.");
        assertThat(template.getBodyAr())
                .isEqualTo("مرحباً {{customerName}}، طلبك جاهز.");
        assertThat(template.getChannel()).isEqualTo(NotificationChannel.IN_APP);
        assertThat(template.getStatus()).isEqualTo(TemplateStatus.ACTIVE);
    }

    @Test
    void updatesContentChannelAndStatusWithoutChangingCode() {
        NotificationTemplate template = template();

        template.updateContent("Payment captured", "تم استلام الدفع",
                "Payment received.", "تم استلام دفعتك.");
        template.changeChannel(NotificationChannel.PUSH);
        template.deactivate();

        assertThat(template.getCode()).isEqualTo("PAYMENT_CAPTURED");
        assertThat(template.getTitleEn()).isEqualTo("Payment captured");
        assertThat(template.getTitleAr()).isEqualTo("تم استلام الدفع");
        assertThat(template.getChannel()).isEqualTo(NotificationChannel.PUSH);
        assertThat(template.getStatus()).isEqualTo(TemplateStatus.INACTIVE);

        template.activate();
        assertThat(template.getStatus()).isEqualTo(TemplateStatus.ACTIVE);
    }

    @Test
    void supportsEverySkbNotificationChannel() {
        assertThat(Arrays.asList(NotificationChannel.values())).containsExactly(
                NotificationChannel.IN_APP,
                NotificationChannel.EMAIL,
                NotificationChannel.SMS,
                NotificationChannel.WHATSAPP,
                NotificationChannel.PUSH);
    }

    @Test
    void rejectsInvalidCodeContentAndChannelWithoutPartialContentUpdate() {
        assertThatThrownBy(() -> new NotificationTemplate("bad-code", "Title", "عنوان",
                "Body", "نص", NotificationChannel.EMAIL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is invalid");
        assertThatThrownBy(() -> new NotificationTemplate(" ", "Title", "عنوان",
                "Body", "نص", NotificationChannel.EMAIL))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("code is required");
        assertThatThrownBy(() -> new NotificationTemplate("CODE", "Title", "عنوان",
                "Body", "نص", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("channel is required");

        NotificationTemplate template = template();
        assertThatThrownBy(() -> template.updateContent(
                "Changed", "عنوان", "<script>alert(1)</script>", "نص"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("bodyEn is invalid");
        assertThat(template.getTitleEn()).isEqualTo("Payment received");
        assertThatThrownBy(() -> template.changeChannel(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("channel is required");
    }

    @Test
    void mapsSkbFieldsAndStringEnumsToTemplateTable() throws Exception {
        assertThat(NotificationTemplate.class.getAnnotation(Table.class).name())
                .isEqualTo("notification_templates");
        assertColumn("code", "code", false, false);
        assertColumn("titleEn", "title_en", false, true);
        assertColumn("titleAr", "title_ar", false, true);
        assertColumn("bodyEn", "body_en", false, true);
        assertColumn("bodyAr", "body_ar", false, true);
        assertThat(NotificationTemplate.class.getDeclaredField("channel")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(NotificationTemplate.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static void assertColumn(String fieldName, String columnName,
            boolean nullable, boolean updatable) throws Exception {
        Column column = NotificationTemplate.class.getDeclaredField(fieldName)
                .getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.updatable()).isEqualTo(updatable);
    }

    private static NotificationTemplate template() {
        return new NotificationTemplate("PAYMENT_CAPTURED", "Payment received",
                "تم استلام الدفع", "Your payment was captured.", "تم استلام دفعتك.",
                NotificationChannel.EMAIL);
    }
}
