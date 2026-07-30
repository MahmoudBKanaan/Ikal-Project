package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.integration.domain.InboxStatus;
import com.ikal.ops.integration.dto.InboxDeduplicationResult;
import com.ikal.ops.integration.service.InboxEventDeduplicationService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentWebhookResult;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import com.ikal.ops.payment.integration.ProviderWebhookRequest;
import com.ikal.ops.payment.integration.VerifiedProviderWebhook;
import com.ikal.ops.payment.repository.PaymentRepository;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPaymentWebhookServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    private static final String BODY_HASH =
            "a205dcfc615aaecccec56e39b0ef2f028ac49c0cc4a94385549b4f73a0e88037";

    @Mock private PaymentProviderRegistry providers;
    @Mock private PaymentProvider provider;
    @Mock private InboxEventDeduplicationService inbox;
    @Mock private PaymentRepository payments;
    @Mock private OrderRepository orders;
    @Mock private AuditService audits;
    @Mock private Order order;

    @Test
    void verifiesSignatureDeduplicatesRechecksProviderAndAuditsStatus() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Payment payment = payment(paymentId, companyId, orderId);
        ProviderWebhookRequest request = request();
        stubVerifiedWebhook(request, eventId, payment);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.AUTHORIZED));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(order.getId()).thenReturn(orderId);
        when(order.getBrandId()).thenReturn(brandId);

        PaymentWebhookResult result = service().handlePaymentWebhook("moyasar", request);

        assertThat(result).isEqualTo(new PaymentWebhookResult(
                eventId, paymentId, PaymentStatus.AUTHORIZED, false));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        verify(inbox).claim("MOYASAR", "event-1", BODY_HASH, NOW);
        verify(payments).save(payment);
        verify(audits).recordPaymentStatusChanged(companyId, null, brandId, null,
                orderId, paymentId, "INITIATED", "AUTHORIZED", "WEBHOOK",
                "Verified provider webhook");
    }

    @Test
    void duplicateVerifiedWebhookDoesNotRepeatProviderCheckMutationOrAudit() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(paymentId, UUID.randomUUID(), UUID.randomUUID());
        ProviderWebhookRequest request = request();
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.providerCode()).thenReturn("MOYASAR");
        when(provider.verifyAndParseWebhook(request)).thenReturn(webhook(PaymentStatus.AUTHORIZED));
        when(inbox.claim("MOYASAR", "event-1", BODY_HASH, NOW)).thenReturn(
                new InboxDeduplicationResult(eventId, InboxStatus.PROCESSED, true));
        when(payments.findByProviderAndProviderPaymentIdAndDeletedAtIsNull(
                "MOYASAR", "provider-pay-1")).thenReturn(Optional.of(payment));

        assertThat(service().handlePaymentWebhook("MOYASAR", request))
                .isEqualTo(new PaymentWebhookResult(
                        eventId, paymentId, PaymentStatus.INITIATED, true));
        verify(provider, never()).verifyPayment(anyString());
        verify(payments, never()).save(any());
        verifyNoInteractions(orders, audits);
    }

    @Test
    void invalidSignatureStopsBeforeInboxOrPaymentLookup() {
        ProviderWebhookRequest request = request();
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyAndParseWebhook(request))
                .thenThrow(new SecurityException("invalid webhook signature"));

        assertThatThrownBy(() -> service().handlePaymentWebhook("MOYASAR", request))
                .isInstanceOf(SecurityException.class)
                .hasMessage("invalid webhook signature");
        verifyNoInteractions(inbox, payments, orders, audits);
    }

    @Test
    void inconsistentProviderRecheckCannotMutatePayment() throws Exception {
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(paymentId, UUID.randomUUID(), UUID.randomUUID());
        ProviderWebhookRequest request = request();
        stubVerifiedWebhook(request, UUID.randomUUID(), payment);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                new ProviderPaymentVerification("provider-pay-1", PaymentStatus.AUTHORIZED,
                        new BigDecimal("1.0000"), "SAR", null));

        assertThatThrownBy(() -> service().handlePaymentWebhook("MOYASAR", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider payment webhook verification is inconsistent");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        verify(payments, never()).save(any());
        verifyNoInteractions(orders, audits);
    }

    @Test
    void webhookStatusCannotOverrideDifferentAuthoritativeProviderApiStatus() throws Exception {
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(paymentId, UUID.randomUUID(), UUID.randomUUID());
        ProviderWebhookRequest request = request();
        stubVerifiedWebhook(request, UUID.randomUUID(), payment);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.FAILED));

        assertThatThrownBy(() -> service().handlePaymentWebhook("moyasar", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider payment webhook verification is inconsistent");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        verify(payments, never()).save(any());
        verifyNoInteractions(orders, audits);
    }

    private void stubVerifiedWebhook(ProviderWebhookRequest request, UUID eventId, Payment payment) {
        when(providers.require(any(String.class))).thenReturn(provider);
        when(provider.providerCode()).thenReturn("MOYASAR");
        when(provider.verifyAndParseWebhook(request)).thenReturn(webhook(PaymentStatus.AUTHORIZED));
        when(inbox.claim("MOYASAR", "event-1", BODY_HASH, NOW)).thenReturn(
                new InboxDeduplicationResult(eventId, InboxStatus.RECEIVED, false));
        when(payments.findByProviderAndProviderPaymentIdAndDeletedAtIsNull(
                "MOYASAR", "provider-pay-1")).thenReturn(Optional.of(payment));
    }

    private DefaultPaymentWebhookService service() {
        return new DefaultPaymentWebhookService(providers, inbox, payments, orders, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static ProviderWebhookRequest request() {
        return new ProviderWebhookRequest(
                "provider-event".getBytes(StandardCharsets.UTF_8),
                Map.of("x-signature", "signature"));
    }

    private static VerifiedProviderWebhook webhook(PaymentStatus status) {
        return new VerifiedProviderWebhook(
                "event-1", "provider-pay-1", status, "provider-ref-1");
    }

    private static ProviderPaymentVerification verification(PaymentStatus status) {
        return new ProviderPaymentVerification("provider-pay-1", status,
                new BigDecimal("42.5000"), "SAR", "provider-ref-1");
    }

    private static Payment payment(UUID id, UUID companyId, UUID orderId) throws Exception {
        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal("42.5000"), "SAR", "MOYASAR",
                "provider-pay-1", "provider-ref-1");
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(payment, id);
        return payment;
    }
}
