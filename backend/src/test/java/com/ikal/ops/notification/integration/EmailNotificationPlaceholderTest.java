package com.ikal.ops.notification.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class EmailNotificationPlaceholderTest {

    @Test
    void emailTemplateProducesProviderNeutralDeliveryRequest() {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_EMAIL",
                "Order ready", "الطلب جاهز", "Your order is ready.", "طلبك جاهز.",
                NotificationChannel.EMAIL);
        UUID notificationId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();

        EmailNotificationRequest request = new EmailNotificationRequest(
                notificationId, recipientId, " Customer@Example.COM ",
                template.getTitleEn(), template.getBodyEn());

        assertThat(template.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(request.notificationId()).isEqualTo(notificationId);
        assertThat(request.recipientUserId()).isEqualTo(recipientId);
        assertThat(request.destination()).isEqualTo("customer@example.com");
        assertThat(request.subject()).isEqualTo(template.getTitleEn());
        assertThat(request.body()).isEqualTo(template.getBodyEn());
    }

    @Test
    void gatewayIsAnAdapterPortAndCanBeImplementedWithoutChangingDomainCode() {
        EmailNotificationGateway gateway = org.mockito.Mockito.mock(
                EmailNotificationGateway.class);
        EmailNotificationRequest request = request();

        gateway.deliver(request);

        verify(gateway).deliver(request);
        assertThat(EmailNotificationGateway.class.isInterface()).isTrue();
        assertThat(Modifier.isAbstract(EmailNotificationGateway.class.getModifiers())).isTrue();
    }

    @Test
    void validatesDestinationAndRequiredDeliveryContent() {
        assertThatThrownBy(() -> new EmailNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "not-an-email", "Subject", "Body"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("destination is invalid");
        assertThatThrownBy(() -> new EmailNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "user@example.com", " ", "Body"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subject is required");
        assertThatThrownBy(() -> new EmailNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "user@example.com", "Subject", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("body is required");
    }

    @Test
    void placeholderCarriesNoProviderCredentialsOrSecrets() {
        assertThat(Arrays.stream(EmailNotificationRequest.class.getRecordComponents())
                .map(component -> component.getName().toLowerCase())
                .toList())
                .noneMatch(name -> name.contains("password")
                        || name.contains("secret")
                        || name.contains("token")
                        || name.contains("apikey")
                        || name.contains("credential"));
    }

    @Test
    void supportsExternalRecipientWithoutInventingAnAppUserIdentity() {
        EmailNotificationRequest request = new EmailNotificationRequest(
                UUID.randomUUID(), null, "applicant@example.com", "Update", "Message");

        assertThat(request.recipientUserId()).isNull();
        assertThat(request.destination()).isEqualTo("applicant@example.com");
    }

    private static EmailNotificationRequest request() {
        return new EmailNotificationRequest(UUID.randomUUID(), UUID.randomUUID(),
                "user@example.com", "Subject", "Body");
    }
}
