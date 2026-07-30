package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPaymentCaptureServiceTest {
    @Mock private PaymentRepository payments;
    @Mock private OrderRepository orders;
    @Mock private PaymentProviderRegistry providers;
    @Mock private PaymentProvider provider;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;
    @Mock private Order order;

    @Test
    void capturesOnlyAfterProviderVerificationWithinOrderScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        Payment payment = authorizedPayment(companyId, orderId, paymentId);
        stubPaymentAndOrder(user, paymentId, payment, orderId);
        when(order.getBrandId()).thenReturn(brandId);
        when(order.getId()).thenReturn(orderId);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(verification());

        PaymentVerificationResult result = service().markPaymentCaptured(paymentId, user);

        assertThat(result).isEqualTo(
                new PaymentVerificationResult(paymentId, PaymentStatus.CAPTURED));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        verify(permissions).require(user, "payment.manage", RequiredScope.brand(brandId));
        verify(payments).save(payment);
        verify(orders, never()).save(any());
        verify(audits).recordPaymentStatusChanged(companyId, null, brandId, user.userId(),
                orderId, paymentId, "AUTHORIZED", "CAPTURED", "PROVIDER_VERIFICATION",
                "Provider verified capture");
    }

    @Test
    void rejectsProviderThatHasNotConfirmedCaptureWithoutMutation() throws Exception {
        CurrentUser user = user(UUID.randomUUID(), Set.of());
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = authorizedPayment(user.ikalCompanyId(), orderId, paymentId);
        stubPaymentAndOrder(user, paymentId, payment, orderId);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                new ProviderPaymentVerification("provider-pay-1", PaymentStatus.AUTHORIZED,
                        new BigDecimal("42.5000"), "SAR", null));

        assertThatThrownBy(() -> service().markPaymentCaptured(paymentId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider has not verified payment as CAPTURED");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        verify(payments, never()).save(any());
        verifyNoInteractions(audits);
    }

    @Test
    void rejectsOutOfScopeOrderBeforeProviderCall() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of(
                new ResolvedScope(ScopeType.BRAND, UUID.randomUUID())));
        Payment payment = authorizedPayment(companyId, orderId, paymentId);
        stubPaymentAndOrder(user, paymentId, payment, orderId);
        when(order.getBrandId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> service().markPaymentCaptured(paymentId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verifyNoInteractions(providers, provider);
        verify(payments, never()).save(any());
    }

    @Test
    void alreadyCapturedPaymentDoesNotCreateDuplicateAuditEvidence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CurrentUser user = user(companyId, Set.of());
        Payment payment = authorizedPayment(companyId, orderId, paymentId);
        payment.markCaptured();
        stubPaymentAndOrder(user, paymentId, payment, orderId);

        assertThat(service().markPaymentCaptured(paymentId, user))
                .isEqualTo(new PaymentVerificationResult(paymentId, PaymentStatus.CAPTURED));
        verify(permissions).require(user, "payment.manage",
                RequiredScope.ikalCompany(companyId));
        verifyNoInteractions(providers, provider, audits);
        verify(payments, never()).save(any());
    }

    private void stubPaymentAndOrder(CurrentUser user, UUID paymentId,
            Payment payment, UUID orderId) {
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
    }

    private DefaultPaymentCaptureService service() {
        return new DefaultPaymentCaptureService(
                payments, orders, providers, permissions, audits);
    }

    private static ProviderPaymentVerification verification() {
        return new ProviderPaymentVerification("provider-pay-1", PaymentStatus.CAPTURED,
                new BigDecimal("42.5000"), "SAR", "provider-ref-1");
    }

    private static Payment authorizedPayment(UUID companyId, UUID orderId, UUID id)
            throws Exception {
        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal("42.5000"), "SAR", "MOYASAR",
                "provider-pay-1", "provider-ref-1");
        payment.markAuthorized();
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(payment, id);
        return payment;
    }

    private static CurrentUser user(UUID companyId, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "payment-manager",
                Set.of("payment.manage"), scopes);
    }
}
