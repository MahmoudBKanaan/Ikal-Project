package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.ManagementPaymentAction;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DefaultManagementPaymentServiceTest {
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final OrderRepository orders = mock(OrderRepository.class);
    private final PaymentProviderRegistry providers = mock(PaymentProviderRegistry.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final AuditService audits = mock(AuditService.class);
    private final DefaultManagementPaymentService service =
            new DefaultManagementPaymentService(payments, orders, providers, permissions, audits);

    @Test
    void returnsServerComputedOrderAggregateAndValidActions() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId, brandId);
        Order order = order(orderId, brandId, OrderStatus.REFUND_REQUESTED, "SAR");
        Payment captured = payment(companyId, orderId, "25.0000");
        captured.markAuthorized();
        captured.markCaptured();
        Payment failed = payment(companyId, orderId, "25.0000");
        failed.markFailed();
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                captured.getId(), companyId)).thenReturn(Optional.of(captured));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(payments.findAllByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAsc(
                orderId, companyId)).thenReturn(List.of(failed, captured));

        var detail = service.getPayment(captured.getId(), user);

        assertThat(detail.orderAggregate().attemptCount()).isEqualTo(2);
        assertThat(detail.orderAggregate().totalAttemptedAmount()).isEqualTo("50.0000");
        assertThat(detail.orderAggregate().capturedAmount()).isEqualTo("25.0000");
        assertThat(detail.orderAggregate().statusCounts())
                .containsEntry(PaymentStatus.CAPTURED, 1L)
                .containsEntry(PaymentStatus.FAILED, 1L);
        assertThat(detail.validActions())
                .contains(ManagementPaymentAction.VERIFY, ManagementPaymentAction.REFUND)
                .doesNotContain(ManagementPaymentAction.MARK_FAILED);
        verify(permissions).require(user, "payment.read", RequiredScope.brand(brandId));
    }

    @Test
    void providerVerificationCanReconcileInitiatedDirectlyToCaptured() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(companyId, brandId);
        Order order = order(orderId, brandId, OrderStatus.PLACED, "SAR");
        Payment payment = payment(companyId, orderId, "42.5000");
        PaymentProvider provider = mock(PaymentProvider.class);
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(payment.getId(), companyId))
                .thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.verifyPayment("provider-payment"))
                .thenReturn(new ProviderPaymentVerification(
                        "provider-payment", PaymentStatus.CAPTURED,
                        new BigDecimal("42.5000"), "SAR", "reference"));

        assertThat(service.verifyPayment(payment.getId(), user).status())
                .isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        verify(permissions).require(user, "payment.manage", RequiredScope.brand(brandId));
        verify(payments).save(payment);
    }

    private static Payment payment(UUID companyId, UUID orderId, String amount) {
        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal(amount), "SAR", "MOYASAR", "provider-payment", "reference");
        setId(payment, UUID.randomUUID());
        return payment;
    }

    private static Order order(UUID orderId, UUID brandId, OrderStatus status, String currency) {
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(orderId);
        when(order.getBrandId()).thenReturn(brandId);
        when(order.getStatus()).thenReturn(status);
        when(order.getCurrency()).thenReturn(currency);
        return order;
    }

    private static CurrentUser user(UUID companyId, UUID brandId) {
        return new CurrentUser(UUID.randomUUID(), companyId, "operator",
                Set.of("payment.read", "payment.manage"),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
    }

    private static void setId(BaseEntity entity, UUID id) {
        try {
            Field field = BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
