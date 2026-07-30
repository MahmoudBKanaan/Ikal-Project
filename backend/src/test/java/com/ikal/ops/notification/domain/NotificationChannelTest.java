package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.notification.repository.NotificationTemplateRepository;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationChannelTest {

    @Test
    void supportsEverySkbNotificationChannelInStableOrder() {
        assertThat(Arrays.asList(NotificationChannel.values())).containsExactly(
                NotificationChannel.IN_APP,
                NotificationChannel.EMAIL,
                NotificationChannel.SMS,
                NotificationChannel.WHATSAPP,
                NotificationChannel.PUSH);
    }

    @Test
    void templateRequiresRetainsAndCanChangeChannel() {
        for (NotificationChannel channel : NotificationChannel.values()) {
            NotificationTemplate template = template(channel);
            assertThat(template.getChannel()).isEqualTo(channel);
        }

        NotificationTemplate template = template(NotificationChannel.IN_APP);
        template.changeChannel(NotificationChannel.WHATSAPP);
        assertThat(template.getChannel()).isEqualTo(NotificationChannel.WHATSAPP);
        assertThatThrownBy(() -> template.changeChannel(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("channel is required");
        assertThatThrownBy(() -> template(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("channel is required");
    }

    @Test
    void mapsChannelAsRequiredMutableStringEnum() throws Exception {
        var field = NotificationTemplate.class.getDeclaredField("channel");
        Column column = field.getAnnotation(Column.class);
        Enumerated enumerated = field.getAnnotation(Enumerated.class);

        assertThat(field.getType()).isEqualTo(NotificationChannel.class);
        assertThat(column.name()).isEqualTo("channel");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isTrue();
        assertThat(column.length()).isEqualTo(30);
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
    }

    @Test
    void repositoryCanFilterActiveTemplatesByChannelAndStatus() throws Exception {
        var method = NotificationTemplateRepository.class.getMethod(
                "findAllByChannelAndStatusAndDeletedAtIsNullOrderByCodeAsc",
                NotificationChannel.class, TemplateStatus.class);

        assertThat(method.getReturnType()).isEqualTo(List.class);
        assertThat(method.getParameterTypes()).containsExactly(
                NotificationChannel.class, TemplateStatus.class);
    }

    @Test
    void schemaConstraintMatchesEverySupportedChannel() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V123__create_notification_templates.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration).contains("ck_notification_templates_channel_valid");
        for (NotificationChannel channel : NotificationChannel.values()) {
            assertThat(migration).contains("'" + channel.name() + "'");
        }
    }

    private static NotificationTemplate template(NotificationChannel channel) {
        return new NotificationTemplate("ORDER_READY", "Order ready", "الطلب جاهز",
                "Your order is ready.", "طلبك جاهز.", channel);
    }
}
