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
class DefaultOrderPreparingServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private PermissionService permissions;
    @Mock private OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    @Mock private OrderPreparationTimingService preparationTiming;
    @Mock private AuditService audits;

    @Test
    void marksKitchenOrderPreparingAndRecordsHistoryAndAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Order order = sentToKitchenOrder(orderId, companyId, brandId, kitchenId);
        CurrentUser user = user(actorId, companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().markPreparing(orderId, user);

        assertThat(result).isEqualTo(
                new OrderTransitionResult(orderId, OrderStatus.PREPARING, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(order.getUpdatedBy()).isEqualTo(actorId);
        verify(permissions).require(
                user, "orders.order.manage", RequiredScope.kitchen(kitchenId));
        verify(orders).save(order);

        ArgumentCaptor<OrderStatusHistory> history =
                ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.PREPARING);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actorId);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);

        verify(audits).recordOrderStatusChanged(companyId, null, brandId, actorId, orderId,
                "SENT_TO_KITCHEN", "PREPARING", "MANAGEMENT");
        verify(kitchenStatusTransitionHook).onTransition(new OrderKitchenStatusTransition(
                orderId, kitchenId, OrderStatus.SENT_TO_KITCHEN, OrderStatus.PREPARING,
                actorId, NOW));
    }

    @Test
    void snapshotsTheLongestMenuItemPreparationTimeOnTheOrder() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = sentToKitchenOrder(orderId, companyId, brandId, kitchenId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(preparationTiming.longestPreparationMinutes(orderId)).thenReturn(18);
        DefaultOrderPreparingService timedService = new DefaultOrderPreparingService(
                orders, histories, permissions, kitchenStatusTransitionHook,
                preparationTiming, audits, Clock.fixed(NOW, ZoneOffset.UTC));

        timedService.markPreparing(orderId, user);

        assertThat(order.getPreparationStartedAt()).isEqualTo(NOW);
        assertThat(order.getPreparationDurationMinutes()).isEqualTo(18);
        assertThat(order.getPreparationDueAt()).isEqualTo(NOW.plusSeconds(18 * 60L));
    }

    @Test
    void rejectsWrongLifecycleStateWithoutPersistenceEvidence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order accepted = acceptedOrder(orderId, companyId, brandId, kitchenId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(accepted));

        assertThatThrownBy(() -> service().markPreparing(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be SENT_TO_KITCHEN");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsMissingAndOutOfScopeOrdersWithoutMutation() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID allowedBrand = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, allowedBrand)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().markPreparing(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID otherId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(otherId, companyId))
                .thenReturn(Optional.of(sentToKitchenOrder(otherId, companyId,
                        UUID.randomUUID(), UUID.randomUUID())));
        assertThatThrownBy(() -> service().markPreparing(otherId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    private DefaultOrderPreparingService service() {
        return new DefaultOrderPreparingService(orders, histories, permissions,
                kitchenStatusTransitionHook, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "order-manager",
                Set.of("orders.order.manage"), scopes);
    }

    private static Order sentToKitchenOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = acceptedOrder(id, company, brand, kitchen);
        order.sendToKitchen();
        return order;
    }

    private static Order acceptedOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = order(id, company, brand, kitchen);
        order.place(NOW.minusSeconds(120));
        order.accept();
        return order;
    }

    private static Order order(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = new Order(company, null, brand, null, kitchen, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        return order;
    }
}
