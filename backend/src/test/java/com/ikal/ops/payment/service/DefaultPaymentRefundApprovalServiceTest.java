package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.payment.command.ApprovePaymentRefundCommand;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderRefundRequest;
import com.ikal.ops.payment.integration.ProviderRefundResult;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPaymentRefundApprovalServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    @Mock private PaymentRepository payments;
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private PaymentProviderRegistry providers;
    @Mock private PaymentProvider provider;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;

    @Test
    void approvesFullRefundWithProviderOrderHistoryAndAudits() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        Order order = refundRequestedOrder(companyId, brandId, orderId);
        Payment payment = capturedPayment(companyId, orderId, paymentId);
        stub(paymentId, user, payment, order);
        when(providers.require("MOYASAR")).thenReturn(provider);
        ApprovePaymentRefundCommand command = command(paymentId, "42.5000");
        when(provider.requestRefund(new ProviderRefundRequest(paymentId, "provider-pay-1",
                command.amount(), "SAR", command.idempotencyKey())))
                .thenReturn(new ProviderRefundResult("refund-1", PaymentStatus.REFUNDED,
                        command.amount(), "SAR"));

        var result = service().approveRefund(command, user);

        assertThat(result.status()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
        verify(permissions).require(user, "orders.refund.approve", RequiredScope.brand(brandId));
        verify(payments).save(payment);
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);
        verify(audits).recordRefundAction(companyId, null, brandId, user.userId(), orderId,
                paymentId, "APPROVED", command.amount(), "SAR", command.reason());
        verify(audits).recordRefundAction(companyId, null, brandId, user.userId(), orderId,
                paymentId, "SUBMITTED_TO_PROVIDER", command.amount(), "SAR",
                "Approved refund submitted to payment provider");
        verify(audits).recordRefundAction(companyId, null, brandId, user.userId(), orderId,
                paymentId, "COMPLETED", command.amount(), "SAR",
                "Payment provider confirmed refund completion");
        verify(audits).recordPaymentStatusChanged(companyId, null, brandId, user.userId(),
                orderId, paymentId, "CAPTURED", "REFUNDED", "PROVIDER_VERIFICATION",
                "Provider completed approved refund");
        verify(audits).recordOrderStatusChanged(companyId, null, brandId, user.userId(),
                orderId, "REFUND_REQUESTED", "REFUNDED", "MANAGEMENT");
    }

    @Test
    void partialRefundKeepsOrderPendingAndDoesNotWriteOrderHistory() throws Exception {
        CurrentUser user = user(UUID.randomUUID(), Set.of());
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Order order = refundRequestedOrder(user.ikalCompanyId(), brandId, orderId);
        Payment payment = capturedPayment(user.ikalCompanyId(), orderId, paymentId);
        stub(paymentId, user, payment, order);
        when(providers.require("MOYASAR")).thenReturn(provider);
        ApprovePaymentRefundCommand command = command(paymentId, "10.0000");
        when(provider.requestRefund(any())).thenReturn(new ProviderRefundResult(
                "refund-1", PaymentStatus.PARTIALLY_REFUNDED, command.amount(), "SAR"));

        assertThat(service().approveRefund(command, user).status())
                .isEqualTo(PaymentStatus.PARTIALLY_REFUNDED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        verify(orders, never()).save(any());
        verify(histories, never()).save(any());
        verify(audits).recordRefundAction(user.ikalCompanyId(), null, brandId,
                user.userId(), orderId, paymentId, "APPROVED", command.amount(), "SAR",
                command.reason());
        verify(audits).recordRefundAction(user.ikalCompanyId(), null, brandId,
                user.userId(), orderId, paymentId, "SUBMITTED_TO_PROVIDER", command.amount(),
                "SAR", "Approved refund submitted to payment provider");
        verify(audits).recordRefundAction(user.ikalCompanyId(), null, brandId,
                user.userId(), orderId, paymentId, "COMPLETED", command.amount(), "SAR",
                "Payment provider confirmed refund completion");
        verify(audits).recordPaymentStatusChanged(user.ikalCompanyId(), null, brandId,
                user.userId(), orderId, paymentId, "CAPTURED", "PARTIALLY_REFUNDED",
                "PROVIDER_VERIFICATION", "Provider completed approved refund");
    }

    @Test
    void rejectsInconsistentProviderRefundWithoutMutationOrAudit() throws Exception {
        CurrentUser user = user(UUID.randomUUID(), Set.of());
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Order order = refundRequestedOrder(user.ikalCompanyId(), UUID.randomUUID(), orderId);
        Payment payment = capturedPayment(user.ikalCompanyId(), orderId, paymentId);
        stub(paymentId, user, payment, order);
        when(providers.require("MOYASAR")).thenReturn(provider);
        when(provider.requestRefund(any())).thenReturn(new ProviderRefundResult(
                "refund-1", PaymentStatus.REFUNDED, new BigDecimal("1.0000"), "SAR"));

        assertThatThrownBy(() -> service().approveRefund(command(paymentId, "10.0000"), user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("provider refund result is inconsistent");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        verify(payments, never()).save(any());
        verify(orders, never()).save(any());
        verifyNoInteractions(histories, audits);
    }

    @Test
    void missingApprovalPermissionStopsBeforeProviderOrMutation() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId,
                "refund-user-without-approval", Set.of(),
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        Order order = refundRequestedOrder(companyId, brandId, orderId);
        Payment payment = capturedPayment(companyId, orderId, paymentId);
        stub(paymentId, user, payment, order);
        doThrow(new AccessDeniedException("Missing permission: orders.refund.approve"))
                .when(permissions).require(
                        user, "orders.refund.approve", RequiredScope.brand(brandId));

        assertThatThrownBy(() -> service().approveRefund(
                        command(paymentId, "10.0000"), user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: orders.refund.approve");
        verifyNoInteractions(providers, provider, histories, audits);
        verify(payments, never()).save(any());
        verify(orders, never()).save(any());
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
    }

    @Test
    void mismatchedScopeIsHiddenBeforeProviderOrMutation() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderBrandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, UUID.randomUUID())));
        Order order = refundRequestedOrder(companyId, orderBrandId, orderId);
        Payment payment = capturedPayment(companyId, orderId, paymentId);
        stub(paymentId, user, payment, order);

        assertThatThrownBy(() -> service().approveRefund(
                        command(paymentId, "10.0000"), user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
        verify(permissions).require(user, "orders.refund.approve",
                RequiredScope.ikalCompany(companyId));
        verifyNoInteractions(providers, provider, histories, audits);
        verify(payments, never()).save(any());
        verify(orders, never()).save(any());
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void matchingKitchenScopeUsesKitchenPermissionBoundary() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        Order order = refundRequestedOrder(companyId, UUID.randomUUID(), orderId);
        CurrentUser user = user(companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, order.getKitchenId())));
        Payment payment = capturedPayment(companyId, orderId, paymentId);
        stub(paymentId, user, payment, order);
        when(providers.require("MOYASAR")).thenReturn(provider);
        ApprovePaymentRefundCommand command = command(paymentId, "10.0000");
        when(provider.requestRefund(any())).thenReturn(new ProviderRefundResult(
                "refund-1", PaymentStatus.PARTIALLY_REFUNDED, command.amount(), "SAR"));

        service().approveRefund(command, user);

        verify(permissions).require(user, "orders.refund.approve",
                RequiredScope.kitchen(order.getKitchenId()));
    }

    private void stub(UUID paymentId, CurrentUser user, Payment payment, Order order) {
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                payment.getOrderId(), user.ikalCompanyId())).thenReturn(Optional.of(order));
    }

    private DefaultPaymentRefundApprovalService service() {
        return new DefaultPaymentRefundApprovalService(payments, orders, histories, providers,
                permissions, audits, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static ApprovePaymentRefundCommand command(UUID paymentId, String amount) {
        return new ApprovePaymentRefundCommand(paymentId, new BigDecimal(amount),
                "Approved customer refund", "refund:" + paymentId);
    }

    private static Payment capturedPayment(UUID companyId, UUID orderId, UUID id)
            throws Exception {
        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal("42.5000"), "SAR", "MOYASAR", "provider-pay-1", null);
        payment.markAuthorized();
        payment.markCaptured();
        setId(payment, id);
        return payment;
    }

    private static Order refundRequestedOrder(UUID companyId, UUID brandId, UUID id)
            throws Exception {
        Order order = new Order(companyId, null, brandId, null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("42.5000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("42.5000"), "SAR", null);
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();
        order.assignKitchen(UUID.randomUUID());
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        order.complete();
        order.requestRefund();
        setId(order, id);
        return order;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }

    private static CurrentUser user(UUID companyId, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "refund-approver",
                Set.of("orders.refund.approve"), scopes);
    }
}
