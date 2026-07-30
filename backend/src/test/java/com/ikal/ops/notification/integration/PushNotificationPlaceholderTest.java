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
class PushNotificationPlaceholderTest {

    @Test
    void pushTemplateProducesLocalizedProviderNeutralRequest() {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_PUSH",
                "Order ready", "الطلب جاهز", "Your order is ready.", "طلبك جاهز للاستلام.",
                NotificationChannel.PUSH);
        UUID notificationId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();

        PushNotificationRequest request = new PushNotificationRequest(
                notificationId, recipientId, " device-registration-destination ",
                template.getTitleAr(), template.getBodyAr());

        assertThat(template.getChannel()).isEqualTo(NotificationChannel.PUSH);
        assertThat(request.notificationId()).isEqualTo(notificationId);
        assertThat(request.recipientUserId()).isEqualTo(recipientId);
        assertThat(request.destination()).isEqualTo("device-registration-destination");
        assertThat(request.title()).isEqualTo(template.getTitleAr());
        assertThat(request.message()).isEqualTo(template.getBodyAr());
    }

    @Test
    void gatewayIsAnAdapterPortAndCanBeImplementedWithoutDomainChanges() {
        PushNotificationGateway gateway = org.mockito.Mockito.mock(
                PushNotificationGateway.class);
        PushNotificationRequest request = request();

        gateway.deliver(request);

        verify(gateway).deliver(request);
        assertThat(PushNotificationGateway.class.isInterface()).isTrue();
        assertThat(Modifier.isAbstract(PushNotificationGateway.class.getModifiers())).isTrue();
    }

    @Test
    void validatesDestinationTitleAndMessageBoundaries() {
        assertInvalid(" ", "Title", "Message", "destination is required");
        assertInvalid("device destination", "Title", "Message", "destination is invalid");
        assertInvalid("device-destination", null, "Message", "title is required");
        assertInvalid("device-destination", "Title", " ", "message is required");
        assertInvalid("device-destination", "x".repeat(256), "Message", "title is invalid");
        assertInvalid("device-destination", "Title", "x".repeat(4097), "message is invalid");
        PushNotificationRequest maximum = new PushNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "device-destination",
                "ع".repeat(255), "ع".repeat(4096));
        assertThat(maximum.title()).hasSize(255);
        assertThat(maximum.message()).hasSize(4096);
    }

    @Test
    void placeholderCarriesNoProviderCredentialsOrSecrets() {
        assertThat(Arrays.stream(PushNotificationRequest.class.getRecordComponents())
                .map(component -> component.getName().toLowerCase())
                .toList())
                .noneMatch(name -> name.contains("password")
                        || name.contains("secret")
                        || name.contains("apikey")
                        || name.contains("credential"));
    }

    private static void assertInvalid(
            String destination, String title, String message, String error) {
        assertThatThrownBy(() -> new PushNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), destination, title, message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(error);
    }

    private static PushNotificationRequest request() {
        return new PushNotificationRequest(UUID.randomUUID(), UUID.randomUUID(),
                "device-destination", "Order ready", "Your order is ready.");
    }
}
