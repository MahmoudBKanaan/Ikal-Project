package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.security.CurrentUser;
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

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerOrderCancellationRequestServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    @Mock private CustomerRepository customers;
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private AuditService audits;

    @Test
    void customerCancelsOwnedCancellableOrderWithRequestEvidence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(company);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(customer.getId()).thenReturn(customerId);
        when(customer.getIkalCompanyId()).thenReturn(company);
        Order order = placedOrder(orderId, company, customerId);
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().requestCancellation(orderId, user);

        assertThat(result).isEqualTo(
                new OrderTransitionResult(orderId, OrderStatus.CANCELLED, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getUpdatedBy()).isEqualTo(user.userId());
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(history.getValue().getReason()).isEqualTo("CUSTOMER_REQUEST");
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);
        verify(audits).recordOrderStatusChanged(company, null, order.getBrandId(), user.userId(),
                orderId, "PLACED", "CANCELLED", "CUSTOMER_REQUEST");
        verify(audits).recordOrderCancelled(company, null, order.getBrandId(), user.userId(),
                orderId, "PLACED", "Customer requested cancellation");
    }

    @Test
    void hidesAnotherCustomersOrderAndDoesNotMutateIt() throws Exception {
        UUID company = UUID.randomUUID();
        CurrentUser user = user(company);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(customer.getId()).thenReturn(UUID.randomUUID());
        when(customer.getIkalCompanyId()).thenReturn(company);
        UUID orderId = UUID.randomUUID();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(placedOrder(orderId, company, UUID.randomUUID())));

        assertThatThrownBy(() -> service().requestCancellation(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    @Test
    void rejectsCancellationAfterFulfillmentHasStarted() throws Exception {
        UUID company = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        CurrentUser user = user(company);
        Customer customer = org.mockito.Mockito.mock(Customer.class);
        when(customer.getId()).thenReturn(customerId);
        when(customer.getIkalCompanyId()).thenReturn(company);
        UUID orderId = UUID.randomUUID();
        Order order = placedOrder(orderId, company, customerId);
        order.accept();
        order.sendToKitchen();
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service().requestCancellation(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from SENT_TO_KITCHEN");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    @Test
    void safelyRejectsMissingOrCrossCompanyCustomerIdentity() {
        UUID company = UUID.randomUUID();
        CurrentUser user = user(company);
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().requestCancellation(UUID.randomUUID(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        Customer crossCompany = org.mockito.Mockito.mock(Customer.class);
        when(crossCompany.getIkalCompanyId()).thenReturn(UUID.randomUUID());
        when(customers.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(crossCompany));
        assertThatThrownBy(() -> service().requestCancellation(UUID.randomUUID(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(orders, never()).findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(histories, audits);
    }

    private DefaultCustomerOrderCancellationRequestService service() {
        return new DefaultCustomerOrderCancellationRequestService(
                customers, orders, histories, audits, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID company) {
        return new CurrentUser(UUID.randomUUID(), company, "customer", Set.of(), Set.of());
    }

    private static Order placedOrder(UUID id, UUID company, UUID customerId) throws Exception {
        Order order = new Order(company, null, UUID.randomUUID(), null, UUID.randomUUID(),
                customerId, UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        order.place(NOW.minusSeconds(60));
        return order;
    }
}
