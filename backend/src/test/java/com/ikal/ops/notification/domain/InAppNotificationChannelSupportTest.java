package com.ikal.ops.notification.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.notification.repository.NotificationRepository;
import com.ikal.ops.notification.repository.NotificationTemplateRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class InAppNotificationChannelSupportTest {

    @Test
    void activeInAppTemplateCanProduceUnreadRecipientNotification() {
        UUID recipientUserId = UUID.randomUUID();
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_IN_APP",
                "Order ready", "الطلب جاهز", "Your order is ready.", "طلبك جاهز.",
                NotificationChannel.IN_APP);

        Notification notification = new Notification(recipientUserId, NotificationType.ORDER,
                template.getTitleEn(), template.getTitleAr(),
                template.getBodyEn(), template.getBodyAr());

        assertThat(template.getChannel()).isEqualTo(NotificationChannel.IN_APP);
        assertThat(template.getStatus()).isEqualTo(TemplateStatus.ACTIVE);
        assertThat(notification.belongsToRecipient(recipientUserId)).isTrue();
        assertThat(notification.getTitleEn()).isEqualTo(template.getTitleEn());
        assertThat(notification.getTitleAr()).isEqualTo(template.getTitleAr());
        assertThat(notification.getMessageEn()).isEqualTo(template.getBodyEn());
        assertThat(notification.getMessageAr()).isEqualTo(template.getBodyAr());
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.UNREAD);
    }

    @Test
    void inAppSupportUsesRecipientInboxAndActiveTemplateQueries() throws Exception {
        var recipientDetail = NotificationRepository.class.getMethod(
                "findByIdAndRecipientUserIdAndDeletedAtIsNull", UUID.class, UUID.class);
        var recipientInbox = NotificationRepository.class.getMethod(
                "findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class);
        var templates = NotificationTemplateRepository.class.getMethod(
                "findAllByChannelAndStatusAndDeletedAtIsNullOrderByCodeAsc",
                NotificationChannel.class, TemplateStatus.class);

        assertThat(recipientDetail.getReturnType()).isEqualTo(Optional.class);
        assertThat(recipientInbox.getReturnType()).isEqualTo(List.class);
        assertThat(templates.getReturnType()).isEqualTo(List.class);
    }

    @Test
    void templateSchemaExplicitlyAllowsInAppChannel() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V123__create_notification_templates.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("ck_notification_templates_channel_valid")
                .contains("'IN_APP'");
    }
}
