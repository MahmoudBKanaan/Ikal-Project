package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.delivery.service.CarrierAssignmentService;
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
class DefaultOrderReadyServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private PermissionService permissions;
    @Mock private OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    @Mock private AuditService audits;
    @Mock private CarrierAssignmentService carrierAssignments;

    @Test
    void marksPreparingOrderReadyAndRecordsEvidence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Order order = preparingOrder(orderId, company, brand, kitchen);
        CurrentUser user = user(actor, company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().markReady(orderId, user);

        assertThat(result).isEqualTo(new OrderTransitionResult(orderId, OrderStatus.READY, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        assertThat(order.getUpdatedBy()).isEqualTo(actor);
        verify(permissions).require(user, "orders.order.manage", RequiredScope.kitchen(kitchen));
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.READY);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actor);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);
        verify(audits).recordOrderStatusChanged(company, null, brand, actor, orderId,
                "PREPARING", "READY", "MANAGEMENT");
        verify(kitchenStatusTransitionHook).onTransition(new OrderKitchenStatusTransition(
                orderId, kitchen, OrderStatus.PREPARING, OrderStatus.READY, actor, NOW));
    }

    @Test
    void readyDeliveryIsAutomaticallyAssignedButRemainsReadyUntilCarrierDispatch() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Order order = preparingOrder(orderId, company, brand, kitchen, OrderType.DELIVERY);
        CurrentUser user = user(actor, company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().markReady(orderId, user);

        assertThat(result.status()).isEqualTo(OrderStatus.READY);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);
        ArgumentCaptor<OrderStatusHistory> historiesCaptor =
                ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(historiesCaptor.capture());
        assertThat(historiesCaptor.getAllValues())
                .extracting(OrderStatusHistory::getToStatus)
                .containsExactly(OrderStatus.READY);
        verify(carrierAssignments).autoAssign(order, actor);
    }

    @Test
    void rejectsManualCompletionUntilLongestItemTimerExpires() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = sentToKitchenOrder(orderId, company, brand, kitchen, OrderType.PICKUP);
        order.markPreparing(NOW.minusSeconds(60), 2);
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service().markReady(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("timer has not completed");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsWrongLifecycleStateWithoutPersistence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = sentToKitchenOrder(orderId, company, brand, kitchen);
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service().markReady(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be PREPARING");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void safelyRejectsMissingAndOutOfScopeOrders() throws Exception {
        UUID company = UUID.randomUUID();
        UUID allowedBrand = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, allowedBrand)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().markReady(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID otherId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(otherId, company))
                .thenReturn(Optional.of(preparingOrder(
                        otherId, company, UUID.randomUUID(), UUID.randomUUID())));
        assertThatThrownBy(() -> service().markReady(otherId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private DefaultOrderReadyService service() {
        return new DefaultOrderReadyService(orders, histories, permissions,
                kitchenStatusTransitionHook, carrierAssignments, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "order-manager",
                Set.of("orders.order.manage"), scopes);
    }

    private static Order preparingOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        return preparingOrder(id, company, brand, kitchen, OrderType.PICKUP);
    }

    private static Order preparingOrder(UUID id, UUID company, UUID brand, UUID kitchen,
            OrderType type) throws Exception {
        Order order = sentToKitchenOrder(id, company, brand, kitchen, type);
        order.markPreparing();
        return order;
    }

    private static Order sentToKitchenOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        return sentToKitchenOrder(id, company, brand, kitchen, OrderType.PICKUP);
    }

    private static Order sentToKitchenOrder(UUID id, UUID company, UUID brand, UUID kitchen,
            OrderType type) throws Exception {
        Order order = new Order(company, null, brand, null, kitchen, null, UUID.randomUUID(),
                type, new BigDecimal("10.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        order.place(NOW.minusSeconds(180));
        order.accept();
        order.sendToKitchen();
        return order;
    }
}
