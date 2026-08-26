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
class WhatsAppNotificationPlaceholderTest {

    @Test
    void whatsappTemplateProducesLocalizedProviderNeutralRequest() {
        NotificationTemplate template = new NotificationTemplate("ORDER_READY_WHATSAPP",
                "Order ready", "الطلب جاهز", "Your order is ready.", "طلبك جاهز للاستلام.",
                NotificationChannel.WHATSAPP);
        UUID notificationId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();

        WhatsAppNotificationRequest request = new WhatsAppNotificationRequest(
                notificationId, recipientId, " +966500000000 ",
                template.getCode().toLowerCase(), " AR ", template.getBodyAr());

        assertThat(template.getChannel()).isEqualTo(NotificationChannel.WHATSAPP);
        assertThat(request.messageId()).isEqualTo(notificationId);
        assertThat(request.recipientReferenceId()).isEqualTo(recipientId);
        assertThat(request.destination()).isEqualTo("+966500000000");
        assertThat(request.templateCode()).isEqualTo("ORDER_READY_WHATSAPP");
        assertThat(request.locale()).isEqualTo("ar");
        assertThat(request.message()).isEqualTo(template.getBodyAr());
    }

    @Test
    void gatewayIsAnAdapterPortAndCanBeImplementedWithoutDomainChanges() {
        WhatsAppNotificationGateway gateway = org.mockito.Mockito.mock(
                WhatsAppNotificationGateway.class);
        WhatsAppNotificationRequest request = request();

        gateway.deliver(request);

        verify(gateway).deliver(request);
        assertThat(WhatsAppNotificationGateway.class.isInterface()).isTrue();
        assertThat(Modifier.isAbstract(WhatsAppNotificationGateway.class.getModifiers())).isTrue();
    }

    @Test
    void validatesAddressTemplateLocaleAndMessage() {
        assertInvalid("0500000000", "ORDER_READY", "ar", "رسالة", "destination is invalid");
        assertInvalid("+966500000000", "bad-code", "ar", "رسالة", "templateCode is invalid");
        assertInvalid("+966500000000", "ORDER_READY", "fr", "Message", "locale is invalid");
        assertInvalid("+966500000000", "ORDER_READY", "en", " ", "message is required");
        assertThat(new WhatsAppNotificationRequest(UUID.randomUUID(), UUID.randomUUID(),
                "+966500000000", "ORDER_READY", "en", "x".repeat(4096)).message())
                .hasSize(4096);
        assertInvalid("+966500000000", "ORDER_READY", "en", "x".repeat(4097),
                "message is invalid");
    }

    @Test
    void placeholderCarriesNoProviderCredentialsOrSecrets() {
        assertThat(Arrays.stream(WhatsAppNotificationRequest.class.getRecordComponents())
                .map(component -> component.getName().toLowerCase())
                .toList())
                .noneMatch(name -> name.contains("password")
                        || name.contains("secret")
                        || name.contains("token")
                        || name.contains("apikey")
                        || name.contains("credential"));
    }

    private static void assertInvalid(String destination, String templateCode,
            String locale, String message, String error) {
        assertThatThrownBy(() -> new WhatsAppNotificationRequest(
                UUID.randomUUID(), UUID.randomUUID(), destination, templateCode, locale, message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(error);
    }

    private static WhatsAppNotificationRequest request() {
        return new WhatsAppNotificationRequest(UUID.randomUUID(), UUID.randomUUID(),
                "+966500000000", "ORDER_READY", "en", "Your order is ready.");
    }
}
