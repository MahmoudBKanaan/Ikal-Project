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
class SmsNotificationPlaceholderTest {

    @Test
    void smsTemplateProducesProviderNeutralArabicDeliveryRequest() {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_SMS",
                "Order ready", "الطلب جاهز", "Your order is ready.", "طلبك جاهز للاستلام.",
                NotificationChannel.SMS);
        UUID notificationId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();

        SmsNotificationRequest request = new SmsNotificationRequest(
                notificationId, recipientId, " +966500000000 ", template.getBodyAr());

        assertThat(template.getChannel()).isEqualTo(NotificationChannel.SMS);
        assertThat(request.notificationId()).isEqualTo(notificationId);
        assertThat(request.recipientUserId()).isEqualTo(recipientId);
        assertThat(request.destination()).isEqualTo("+966500000000");
        assertThat(request.message()).isEqualTo(template.getBodyAr());
    }

    @Test
    void gatewayIsAnAdapterPortAndCanBeImplementedWithoutDomainChanges() {
        SmsNotificationGateway gateway = org.mockito.Mockito.mock(SmsNotificationGateway.class);
        SmsNotificationRequest request = request();

        gateway.deliver(request);

        verify(gateway).deliver(request);
        assertThat(SmsNotificationGateway.class.isInterface()).isTrue();
        assertThat(Modifier.isAbstract(SmsNotificationGateway.class.getModifiers())).isTrue();
    }

    @Test
    void validatesE164DestinationAndMessageBoundaries() {
        assertThatThrownBy(() -> new SmsNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "0500000000", "Message"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("destination is invalid");
        assertThatThrownBy(() -> new SmsNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), null, "Message"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("destination is required");
        assertThatThrownBy(() -> new SmsNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "+966500000000", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("message is required");
        assertThatThrownBy(() -> new SmsNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), "+966500000000", "x".repeat(1601)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("message is invalid");
        assertThat(new SmsNotificationRequest(UUID.randomUUID(), UUID.randomUUID(),
                "+966500000000", "ع".repeat(1600)).message()).hasSize(1600);
    }

    @Test
    void placeholderCarriesNoProviderCredentialsOrSecrets() {
        assertThat(Arrays.stream(SmsNotificationRequest.class.getRecordComponents())
                .map(component -> component.getName().toLowerCase())
                .toList())
                .noneMatch(name -> name.contains("password")
                        || name.contains("secret")
                        || name.contains("token")
                        || name.contains("apikey")
                        || name.contains("credential"));
    }

    private static SmsNotificationRequest request() {
        return new SmsNotificationRequest(UUID.randomUUID(), UUID.randomUUID(),
                "+966500000000", "Your order is ready.");
    }
}
