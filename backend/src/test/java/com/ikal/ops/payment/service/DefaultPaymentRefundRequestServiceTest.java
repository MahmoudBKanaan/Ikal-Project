package com.ikal.ops.payment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderRefundRequestService;
import com.ikal.ops.payment.command.RequestPaymentRefundCommand;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.dto.PaymentRefundRequestResult;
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
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPaymentRefundRequestServiceTest {
    @Mock private PaymentRepository payments;
    @Mock private OrderRepository orders;
    @Mock private OrderRefundRequestService orderRefunds;
    @Mock private AuditService audits;
    @Mock private Order order;

    @Test
    void requestsBoundedRefundThroughScopedOrderWorkflowAndAuditsIt() throws Exception {
        CurrentUser user = user();
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Payment payment = capturedPayment(user.ikalCompanyId(), orderId, paymentId);
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
        when(order.getId()).thenReturn(orderId);
        when(order.getBrandId()).thenReturn(brandId);
        RequestPaymentRefundCommand command = new RequestPaymentRefundCommand(
                paymentId, new BigDecimal("10.0000"), "Customer returned item");

        PaymentRefundRequestResult result = service().requestRefund(command, user);

        assertThat(result).isEqualTo(new PaymentRefundRequestResult(
                paymentId, orderId, new BigDecimal("10.0000"), "SAR", "REQUESTED"));
        verify(orderRefunds).requestRefund(orderId, user);
        verify(audits).recordRefundAction(user.ikalCompanyId(), null, brandId,
                user.userId(), orderId, paymentId, "REQUESTED",
                new BigDecimal("10.0000"), "SAR", "Customer returned item");
        assertThat(payment.getStatus().name()).isEqualTo("CAPTURED");
    }

    @Test
    void rejectsAmountAboveCapturedPaymentBeforeOrderMutation() throws Exception {
        CurrentUser user = user();
        UUID paymentId = UUID.randomUUID();
        Payment payment = capturedPayment(
                user.ikalCompanyId(), UUID.randomUUID(), paymentId);
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        RequestPaymentRefundCommand command = new RequestPaymentRefundCommand(
                paymentId, new BigDecimal("42.5001"), "Requested refund");

        assertThatThrownBy(() -> service().requestRefund(command, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("refund amount exceeds captured payment amount");
        verifyNoInteractions(orders, orderRefunds, audits);
    }

    @Test
    void rejectsPaymentThatHasNotBeenCaptured() throws Exception {
        CurrentUser user = user();
        UUID paymentId = UUID.randomUUID();
        Payment payment = payment(user.ikalCompanyId(), UUID.randomUUID(), paymentId);
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service().requestRefund(new RequestPaymentRefundCommand(
                        paymentId, BigDecimal.ONE, "Requested refund"), user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("refund requires a CAPTURED payment");
        verify(orders, never()).findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(orderRefunds, audits);
    }

    @Test
    void hidesCrossTenantOrMissingPayment() {
        CurrentUser user = user();
        UUID paymentId = UUID.randomUUID();
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().requestRefund(new RequestPaymentRefundCommand(
                        paymentId, BigDecimal.ONE, "Requested refund"), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verifyNoInteractions(orders, orderRefunds, audits);
    }

    @Test
    void delegatedRefundPermissionDenialProducesNoPaymentRefundAudit() throws Exception {
        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "unauthorized-refund-user", Set.of(), Set.of());
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Payment payment = capturedPayment(user.ikalCompanyId(), orderId, paymentId);
        when(payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                paymentId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(order));
        when(order.getId()).thenReturn(orderId);
        doThrow(new AccessDeniedException("Missing permission: orders.order.refund"))
                .when(orderRefunds).requestRefund(orderId, user);

        assertThatThrownBy(() -> service().requestRefund(new RequestPaymentRefundCommand(
                        paymentId, BigDecimal.ONE, "Requested refund"), user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: orders.order.refund");
        verifyNoInteractions(audits);
        assertThat(payment.getStatus().name()).isEqualTo("CAPTURED");
    }

    private DefaultPaymentRefundRequestService service() {
        return new DefaultPaymentRefundRequestService(payments, orders, orderRefunds, audits);
    }

    private static Payment capturedPayment(UUID companyId, UUID orderId, UUID id)
            throws Exception {
        Payment payment = payment(companyId, orderId, id);
        payment.markAuthorized();
        payment.markCaptured();
        return payment;
    }

    private static Payment payment(UUID companyId, UUID orderId, UUID id) throws Exception {
        Payment payment = new Payment(companyId, orderId, PaymentMethod.MADA,
                new BigDecimal("42.5000"), "SAR", "MOYASAR",
                "provider-pay-1", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(payment, id);
        return payment;
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "refund-manager",
                Set.of("orders.order.refund"), Set.of());
    }
}
