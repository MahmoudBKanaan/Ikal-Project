package com.ikal.ops.order.service;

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
class DefaultOrderKitchenDispatchServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private OrderOutletAvailabilityValidator outletAvailabilityValidator;
    @Mock private OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    @Mock private OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;

    @Test
    void sendsAcceptedOrderToAssignedKitchenAndRecordsEvidence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Order order = acceptedOrder(orderId, companyId, brandId, kitchenId);
        CurrentUser user = user(actorId, companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().sendToKitchen(orderId, user);

        assertThat(result).isEqualTo(
                new OrderTransitionResult(orderId, OrderStatus.SENT_TO_KITCHEN, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(order.getUpdatedBy()).isEqualTo(actorId);
        verify(permissions).require(
                user, "orders.order.manage", RequiredScope.kitchen(kitchenId));
        verify(outletAvailabilityValidator).validateRouting(companyId, brandId, null);
        verify(kitchenAvailabilityValidator).validate(
                companyId, brandId, null, kitchenId);
        verify(orders).save(order);

        ArgumentCaptor<OrderStatusHistory> history =
                ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actorId);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);

        verify(audits).recordOrderStatusChanged(companyId, null, brandId, actorId, orderId,
                "ACCEPTED", "SENT_TO_KITCHEN", "MANAGEMENT");
        verify(kitchenStatusTransitionHook).onTransition(new OrderKitchenStatusTransition(
                orderId, kitchenId, OrderStatus.ACCEPTED, OrderStatus.SENT_TO_KITCHEN,
                actorId, NOW));
    }

    @Test
    void rejectsAcceptedOrderWithoutAssignedKitchenBeforePersistence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = acceptedOrder(orderId, companyId, brandId, null);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service().sendToKitchen(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchenId is required");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsWrongLifecycleStateBeforePersistence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order placed = order(orderId, companyId, brandId, kitchenId);
        placed.place(NOW.minusSeconds(60));
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(placed));

        assertThatThrownBy(() -> service().sendToKitchen(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be ACCEPTED");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(kitchenAvailabilityValidator, never()).validate(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(outletAvailabilityValidator, never()).validateRouting(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsOutletThatBecameUnavailableBeforeRouting() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = acceptedOrder(orderId, companyId, brandId, outletId, kitchenId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        doThrow(new IllegalArgumentException("Outlet is unavailable"))
                .when(outletAvailabilityValidator)
                .validateRouting(companyId, brandId, outletId);

        assertThatThrownBy(() -> service().sendToKitchen(orderId, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Outlet is unavailable");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        verify(kitchenAvailabilityValidator, never()).validate(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    @Test
    void rejectsKitchenThatBecameUnavailableBeforeRouting() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = acceptedOrder(orderId, companyId, brandId, kitchenId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        doThrow(new IllegalArgumentException("Kitchen is unavailable"))
                .when(kitchenAvailabilityValidator)
                .validate(companyId, brandId, null, kitchenId);

        assertThatThrownBy(() -> service().sendToKitchen(orderId, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Kitchen is unavailable");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    @Test
    void rejectsMissingAndOutOfScopeOrdersWithoutMutation() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID allowedKitchen = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, allowedKitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().sendToKitchen(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID otherId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(otherId, companyId))
                .thenReturn(Optional.of(acceptedOrder(otherId, companyId,
                        UUID.randomUUID(), UUID.randomUUID())));
        assertThatThrownBy(() -> service().sendToKitchen(otherId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    private DefaultOrderKitchenDispatchService service() {
        return new DefaultOrderKitchenDispatchService(orders, histories,
                outletAvailabilityValidator, kitchenAvailabilityValidator,
                kitchenStatusTransitionHook, permissions, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "order-manager",
                Set.of("orders.order.manage"), scopes);
    }

    private static Order acceptedOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        return acceptedOrder(id, company, brand, null, kitchen);
    }

    private static Order acceptedOrder(UUID id, UUID company, UUID brand, UUID outlet, UUID kitchen)
            throws Exception {
        Order order = order(id, company, brand, outlet, kitchen);
        order.place(NOW.minusSeconds(120));
        order.accept();
        return order;
    }

    private static Order order(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        return order(id, company, brand, null, kitchen);
    }

    private static Order order(UUID id, UUID company, UUID brand, UUID outlet, UUID kitchen)
            throws Exception {
        Order order = new Order(company, null, brand, outlet, kitchen, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        return order;
    }
}
