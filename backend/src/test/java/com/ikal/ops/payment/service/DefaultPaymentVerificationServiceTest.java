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
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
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
class DefaultPaymentVerificationServiceTest {
    @Mock private CustomerRepository customers;
    @Mock private OrderRepository orders;
    @Mock private PaymentRepository payments;
    @Mock private PaymentProviderRegistry providers;
    @Mock private PaymentProvider provider;
    @Mock private AuditService audits;
    @Mock private Customer customer;
    @Mock private Order order;

    @Test
    void appliesProviderVerifiedStatusAndAuditsTransition() throws Exception {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        ownedPayment(user, customerId, orderId, paymentId, payment);
        when(order.getId()).thenReturn(orderId);
        when(order.getBrandId()).thenReturn(brandId);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.AUTHORIZED, "42.5000", "SAR"));

        PaymentVerificationResult result = service().verifyPayment(paymentId, user);

        assertThat(result).isEqualTo(
                new PaymentVerificationResult(paymentId, PaymentStatus.AUTHORIZED));
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        verify(payments).save(payment);
        verify(audits).recordPaymentStatusChanged(user.ikalCompanyId(), null, brandId,
                user.userId(), orderId, paymentId, "INITIATED", "AUTHORIZED", "API",
                "Provider API verification");
    }

    @Test
    void rejectsProviderMoneyMismatchWithoutMutatingOrAuditing() throws Exception {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        ownedPayment(user, UUID.randomUUID(), orderId, paymentId, payment);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.AUTHORIZED, "1.0000", "SAR"));

        assertThatThrownBy(() -> service().verifyPayment(paymentId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider payment verification is inconsistent");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        verify(payments, never()).save(any());
        verifyNoInteractions(audits);
    }

    @Test
    void rejectsProviderCurrencyMismatchWithoutMutatingOrAuditing() throws Exception {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        ownedPayment(user, UUID.randomUUID(), orderId, paymentId, payment);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.AUTHORIZED, "42.5000", "USD"));

        assertThatThrownBy(() -> service().verifyPayment(paymentId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider payment verification is inconsistent");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        verify(payments, never()).save(any());
        verifyNoInteractions(audits);
    }

    @Test
    void rejectsMissingProviderVerificationWithoutMutatingOrAuditing() throws Exception {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        ownedPayment(user, UUID.randomUUID(), orderId, paymentId, payment);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(null);

        assertThatThrownBy(() -> service().verifyPayment(paymentId, user))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("provider payment verification is required");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.INITIATED);
        verify(payments, never()).save(any());
        verifyNoInteractions(audits);
    }

    @Test
    void providerCannotRegressAnAuthorizedPaymentToInitiated() throws Exception {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        payment.markAuthorized();
        ownedPayment(user, UUID.randomUUID(), orderId, paymentId, payment);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.INITIATED, "42.5000", "SAR"));

        assertThatThrownBy(() -> service().verifyPayment(paymentId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider cannot reverse payment to INITIATED");

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        verify(payments, never()).save(any());
        verifyNoInteractions(audits);
    }

    @Test
    void hidesAnotherCustomersPaymentBeforeProviderVerification() throws Exception {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);
        when(customer.getId()).thenReturn(UUID.randomUUID());
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
        when(order.belongsToCustomer(any())).thenReturn(false);

        assertThatThrownBy(() -> service().verifyPayment(paymentId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(providers, never()).require(any());
        verify(provider, never()).verifyPayment(any());
    }

    @Test
    void identicalProviderStatusIsIdempotentAndProducesNoDuplicateAudit() throws Exception {
        CurrentUser user = user();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), orderId, paymentId);
        ownedPayment(user, UUID.randomUUID(), orderId, paymentId, payment);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-pay-1")).thenReturn(
                verification(PaymentStatus.INITIATED, "42.5000", "SAR"));

        assertThat(service().verifyPayment(paymentId, user).status())
                .isEqualTo(PaymentStatus.INITIATED);
        verify(payments, never()).save(any());
        verifyNoInteractions(audits);
    }

    private void ownedPayment(CurrentUser user, UUID customerId, UUID orderId,
            UUID paymentId, Payment payment) {
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getStatus()).thenReturn(CustomerStatus.ACTIVE);
        when(customer.getId()).thenReturn(customerId);
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
    }

    private DefaultPaymentVerificationService service() {
        return new DefaultPaymentVerificationService(
                customers, orders, payments, providers, audits);
    }

    private static ProviderPaymentVerification verification(
            PaymentStatus status, String amount, String currency) {
        return new ProviderPaymentVerification("provider-pay-1", status,
                new BigDecimal(amount), currency, "provider-ref-1");
    }

    private static Payment payment(UUID companyId, UUID orderId, UUID paymentId)
            throws Exception {
        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal("42.5000"), "SAR", "MOYASAR",
                "provider-pay-1", "provider-ref-1");
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(payment, paymentId);
        return payment;
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "customer", Set.of(), Set.of());
    }
}
