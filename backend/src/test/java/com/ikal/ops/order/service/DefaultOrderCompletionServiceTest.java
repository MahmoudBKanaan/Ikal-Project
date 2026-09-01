package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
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

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultOrderCompletionServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private PermissionService permissions;
    @Mock private OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    @Mock private OrderLoyaltyLifecycleService loyalty;
    @Mock private AuditService audits;

    @Test
    void completesReadyPickupOrderAndRecordsEvidence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Order order = readyOrder(orderId, company, brand, kitchen, OrderType.PICKUP);
        CurrentUser user = user(actor, company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().completeOrder(orderId, user);

        assertThat(result).isEqualTo(
                new OrderTransitionResult(orderId, OrderStatus.COMPLETED, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getUpdatedBy()).isEqualTo(actor);
        verify(permissions).require(
                user, "orders.order.complete", RequiredScope.kitchen(kitchen));
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.READY);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actor);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);
        verify(audits).recordOrderStatusChanged(company, null, brand, actor, orderId,
                "READY", "COMPLETED", "MANAGEMENT");
        verify(kitchenStatusTransitionHook).onTransition(new OrderKitchenStatusTransition(
                orderId, kitchen, OrderStatus.READY, OrderStatus.COMPLETED, actor, NOW));
        verify(loyalty).awardForCompletedOrder(order, actor);
    }

    @Test
    void completesDeliveryOnlyAfterDispatchAndAuditsActualPreviousStatus() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order delivery = readyOrder(orderId, company, brand, kitchen, OrderType.DELIVERY);
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, brand)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(delivery));

        assertThatThrownBy(() -> service().completeOrder(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("delivery order must be out for delivery");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());

        delivery.markOutForDelivery();
        service().completeOrder(orderId, user);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        verify(audits).recordOrderStatusChanged(company, null, brand, user.userId(), orderId,
                "OUT_FOR_DELIVERY", "COMPLETED", "MANAGEMENT");
    }

    @Test
    void rejectsInvalidStateAndUnavailableOrdersWithoutMutation() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, brand)));
        Order preparing = preparingOrder(orderId, company, brand, kitchen, OrderType.PICKUP);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(preparing));
        assertThatThrownBy(() -> service().completeOrder(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot complete from PREPARING");

        UUID missing = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(missing, company))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().completeOrder(missing, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void safelyRejectsOutOfScopeOrder() throws Exception {
        UUID company = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, UUID.randomUUID())));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(readyOrder(orderId, company, UUID.randomUUID(),
                        UUID.randomUUID(), OrderType.PICKUP)));
        assertThatThrownBy(() -> service().completeOrder(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private DefaultOrderCompletionService service() {
        DefaultOrderCompletionService service = new DefaultOrderCompletionService(
                orders, histories, permissions,
                kitchenStatusTransitionHook, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
        service.setLoyalty(loyalty);
        return service;
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "order-manager",
                Set.of("orders.order.complete"), scopes);
    }

    private static Order readyOrder(UUID id, UUID company, UUID brand, UUID kitchen, OrderType type)
            throws Exception {
        Order order = preparingOrder(id, company, brand, kitchen, type);
        order.markReady();
        return order;
    }

    private static Order preparingOrder(
            UUID id, UUID company, UUID brand, UUID kitchen, OrderType type) throws Exception {
        Order order = new Order(company, null, brand, null, kitchen, null, UUID.randomUUID(), type,
                new BigDecimal("10.0000"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        order.place(NOW.minusSeconds(240));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        return order;
    }
}
