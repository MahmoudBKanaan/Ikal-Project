package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.delivery.service.CarrierAssignmentService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class KitchenOrderActionsFinancialTotalsTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private OutletRepository outlets;
    @Mock private Outlet outlet;
    @Mock private OrderOutletAvailabilityValidator outletAvailabilityValidator;
    @Mock private OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    @Mock private OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;
    @Mock private CarrierAssignmentService carrierAssignments;

    @Test
    void dispatchPreparingReadyAndCompletionCannotChangeAuthoritativeTotals() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Order order = order(orderId, companyId, brandId, outletId, kitchenId);
        order.place(NOW.minusSeconds(120));
        order.accept();
        CurrentUser kitchenUser = new CurrentUser(actorId, companyId, "kitchen-user",
                Set.of("orders.order.manage", "orders.order.complete"),
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        dispatchService(clock).sendToKitchen(orderId, kitchenUser);
        assertTotals(order);
        preparingService(clock).markPreparing(orderId, kitchenUser);
        assertTotals(order);
        readyService(clock).markReady(orderId, kitchenUser);
        assertTotals(order);
        completionService(clock).completeOrder(orderId, kitchenUser);
        assertTotals(order);

        verify(orders, times(4)).save(order);
    }

    @Test
    void kitchenScopedAcceptanceAndCancellationCannotChangeAuthoritativeTotals()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Order order = order(orderId, companyId, brandId, outletId, kitchenId);
        order.place(NOW.minusSeconds(60));
        CurrentUser kitchenUser = new CurrentUser(actorId, companyId, "kitchen-user",
                Set.of("orders.order.accept", "orders.order.cancel"),
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(outlets.findAccessibleById(outletId)).thenReturn(Optional.of(outlet));
        when(outlet.getStatus()).thenReturn(OutletStatus.ACTIVE);
        when(outlet.getIkalCompanyId()).thenReturn(companyId);
        when(outlet.getBrandId()).thenReturn(brandId);
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

        new DefaultOrderAcceptanceService(
                orders, histories, outlets, kitchenAvailabilityValidator,
                permissions, audits, clock)
                .acceptOrder(orderId, kitchenUser);
        assertTotals(order);
        new DefaultOrderCancellationService(orders, histories, permissions, audits, clock)
                .cancelOrder(orderId, kitchenUser);
        assertTotals(order);

        verify(orders, times(2)).save(order);
    }

    private DefaultOrderKitchenDispatchService dispatchService(Clock clock) {
        return new DefaultOrderKitchenDispatchService(orders, histories,
                outletAvailabilityValidator, kitchenAvailabilityValidator,
                kitchenStatusTransitionHook, permissions, audits, clock);
    }

    private DefaultOrderPreparingService preparingService(Clock clock) {
        return new DefaultOrderPreparingService(orders, histories, permissions,
                kitchenStatusTransitionHook, audits, clock);
    }

    private DefaultOrderReadyService readyService(Clock clock) {
        return new DefaultOrderReadyService(orders, histories, permissions,
                kitchenStatusTransitionHook, carrierAssignments, audits, clock);
    }

    private DefaultOrderCompletionService completionService(Clock clock) {
        return new DefaultOrderCompletionService(orders, histories, permissions,
                kitchenStatusTransitionHook, audits, clock);
    }

    private static Order order(UUID id, UUID companyId, UUID brandId,
            UUID outletId, UUID kitchenId) throws Exception {
        Order order = new Order(companyId, null, brandId, outletId, kitchenId, null,
                UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), new BigDecimal("10.0000"),
                new BigDecimal("5.0000"), new BigDecimal("14.2500"),
                new BigDecimal("109.2500"), "SAR", null);
        Field idField = BaseEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(order, id);
        return order;
    }

    private static void assertTotals(Order order) {
        assertThat(order.getSubtotal()).isEqualByComparingTo("100.0000");
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("10.0000");
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("5.0000");
        assertThat(order.getTaxTotal()).isEqualByComparingTo("14.2500");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("109.2500");
        assertThat(order.getCurrency()).isEqualTo("SAR");
    }
}
