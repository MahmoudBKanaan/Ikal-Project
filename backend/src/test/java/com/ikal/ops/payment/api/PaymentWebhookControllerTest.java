package com.ikal.ops.payment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentWebhookResult;
import com.ikal.ops.payment.integration.ProviderWebhookRequest;
import com.ikal.ops.payment.service.PaymentWebhookService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestMapping;

class PaymentWebhookControllerTest {
    @Test
    void forwardsTheExactRawBodyAndHeadersToSignatureVerification() {
        PaymentWebhookService service = mock(PaymentWebhookService.class);
        PaymentWebhookController controller = new PaymentWebhookController(service);
        byte[] body = "{\"event\":\"captured\"}".getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.add("x-signature", "signed-value");
        PaymentWebhookResult expected = new PaymentWebhookResult(
                UUID.randomUUID(), UUID.randomUUID(), PaymentStatus.CAPTURED, false);
        when(service.handlePaymentWebhook(
                org.mockito.ArgumentMatchers.eq("moyasar"),
                org.mockito.ArgumentMatchers.any())).thenReturn(expected);

        assertThat(controller.receivePaymentProviderWebhook("moyasar", headers, body).data())
                .isEqualTo(expected);
        ArgumentCaptor<ProviderWebhookRequest> request =
                ArgumentCaptor.forClass(ProviderWebhookRequest.class);
        verify(service).handlePaymentWebhook(
                org.mockito.ArgumentMatchers.eq("moyasar"), request.capture());
        assertThat(request.getValue().body()).containsExactly(body);
        assertThat(request.getValue().headers()).containsEntry("x-signature", "signed-value");
        assertThat(request.getValue().toString()).doesNotContain("captured", "signed-value");
    }

    @Test
    void usesTheCanonicalSignedWebhookPath() {
        assertThat(PaymentWebhookController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/webhooks/payments");
    }
}
