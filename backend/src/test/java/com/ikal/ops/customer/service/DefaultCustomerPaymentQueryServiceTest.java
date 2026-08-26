package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerPaymentResponse;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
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
class DefaultCustomerPaymentQueryServiceTest {
    @Mock private CustomerRepository customers;
    @Mock private OrderRepository orders;
    @Mock private PaymentRepository payments;
    @Mock private Customer customer;
    @Mock private Order order;
    @Mock private Payment payment;

    @Test
    void returnsLatestPaymentForOwnedOrder() {
        CurrentUser user = user();
        UUID orderId = ownedOrder(user);
        UUID paymentId = UUID.randomUUID();
        when(payments.findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                orderId, user.ikalCompanyId())).thenReturn(Optional.of(payment));
        when(payment.getId()).thenReturn(paymentId);
        when(payment.getOrderId()).thenReturn(orderId);
        when(payment.getStatus()).thenReturn(PaymentStatus.CAPTURED);
        when(payment.getProviderReference()).thenReturn("PM-458210");
        when(payment.getAmount()).thenReturn(new BigDecimal("104.6000"));
        when(payment.getCurrency()).thenReturn("SAR");
        when(payment.getMethod()).thenReturn(PaymentMethod.MADA);

        CustomerPaymentResponse result = service().getLatestPayment(orderId, user);

        assertThat(result.id()).isEqualTo(paymentId);
        assertThat(result.status()).isEqualTo("CAPTURED");
        assertThat(result.providerReference()).isEqualTo("PM-458210");
        assertThat(result.amount()).isEqualByComparingTo("104.6000");
    }

    @Test
    void returnsExplicitNotStartedStateWhenOrderHasNoPaymentAttempt() {
        CurrentUser user = user();
        UUID orderId = ownedOrder(user);
        when(payments.findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                orderId, user.ikalCompanyId())).thenReturn(Optional.empty());
        when(order.getId()).thenReturn(orderId);
        when(order.getGrandTotal()).thenReturn(new BigDecimal("104.6000"));
        when(order.getCurrency()).thenReturn("SAR");

        CustomerPaymentResponse result = service().getLatestPayment(orderId, user);

        assertThat(result.id()).isNull();
        assertThat(result.status()).isEqualTo("NOT_STARTED");
        assertThat(result.amount()).isEqualByComparingTo("104.6000");
        assertThat(result.paymentMethod()).isNull();
    }

    @Test
    void hidesAnotherCustomersOrderBeforeReadingPayments() {
        CurrentUser user = user();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId()))
                .thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(false);

        assertThatThrownBy(() -> service().getLatestPayment(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(payments, never())
                .findFirstByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private UUID ownedOrder(CurrentUser user) {
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId()))
                .thenReturn(Optional.of(order));
        when(order.belongsToCustomer(customerId)).thenReturn(true);
        return orderId;
    }

    private DefaultCustomerPaymentQueryService service() {
        return new DefaultCustomerPaymentQueryService(customers, orders, payments);
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
    }
}
