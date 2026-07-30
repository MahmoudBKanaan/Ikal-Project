package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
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
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.repository.OutletRepository;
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
class DefaultOrderAcceptanceServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");

    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private OutletRepository outlets;
    @Mock private OrderKitchenAvailabilityValidator kitchenAvailability;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;

    @Test
    void acceptsPlacedOrderWithinBrandScopeAndRecordsHistoryAndAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Order order = placedOrder(orderId, companyId, brandId, null);
        CurrentUser user = user(actorId, companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().acceptOrder(orderId, user);

        assertThat(result).isEqualTo(new OrderTransitionResult(orderId, OrderStatus.ACCEPTED, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(order.getUpdatedBy()).isEqualTo(actorId);
        verify(permissions).require(user, "orders.order.accept", RequiredScope.brand(brandId));
        verify(kitchenAvailability).validate(companyId, brandId, null, null);
        verify(orders).save(order);

        ArgumentCaptor<OrderStatusHistory> history =
                ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actorId);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);

        verify(audits).recordOrderStatusChanged(companyId, null, brandId, actorId, orderId,
                "PLACED", "ACCEPTED", "MANAGEMENT");
    }

    @Test
    void usesMostSpecificMatchingKitchenScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), companyId, Set.of(
                new ResolvedScope(ScopeType.BRAND, brandId),
                new ResolvedScope(ScopeType.KITCHEN, kitchenId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(placedOrder(orderId, companyId, brandId, kitchenId)));

        service().acceptOrder(orderId, user);

        verify(permissions).require(
                user, "orders.order.accept", RequiredScope.kitchen(kitchenId));
        verify(kitchenAvailability).validate(companyId, brandId, null, kitchenId);
    }

    @Test
    void rejectsMissingAndOutOfScopeOrdersWithoutMutationEvidence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID allowedBrand = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, allowedBrand)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().acceptOrder(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID otherId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(otherId, companyId))
                .thenReturn(Optional.of(placedOrder(
                        otherId, companyId, UUID.randomUUID(), null)));
        assertThatThrownBy(() -> service().acceptOrder(otherId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAnyLifecycleStateOtherThanPlacedWithoutPersistence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order draft = order(orderId, companyId, brandId, null);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service().acceptOrder(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be PLACED");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void acceptsOrderOnlyWhenItsOutletIsActiveAndMatchesCompanyAndBrand() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = placedOrderWithOutlet(orderId, companyId, brandId, outletId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(outlets.findAccessibleById(outletId))
                .thenReturn(Optional.of(outlet(outletId, companyId, brandId)));

        service().acceptOrder(orderId, user);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        verify(outlets).findAccessibleById(outletId);
        verify(orders).save(order);
    }

    @Test
    void rejectsAcceptanceWhenOutletIsInactiveOrMissingWithoutMutationEvidence() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = placedOrderWithOutlet(orderId, companyId, brandId, outletId);
        Outlet inactive = outlet(outletId, companyId, brandId);
        inactive.deactivate("Temporarily closed");
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(outlets.findAccessibleById(outletId)).thenReturn(Optional.of(inactive));

        assertOutletUnavailable(() -> service().acceptOrder(orderId, user));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);

        UUID missingOrderId = UUID.randomUUID();
        UUID missingOutletId = UUID.randomUUID();
        Order missingOutletOrder = placedOrderWithOutlet(
                missingOrderId, companyId, brandId, missingOutletId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(missingOrderId, companyId))
                .thenReturn(Optional.of(missingOutletOrder));
        when(outlets.findAccessibleById(missingOutletId)).thenReturn(Optional.empty());

        assertOutletUnavailable(() -> service().acceptOrder(missingOrderId, user));
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAcceptanceWhenOutletBelongsToAnotherCompanyOrBrand() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = placedOrderWithOutlet(orderId, companyId, brandId, outletId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        when(outlets.findAccessibleById(outletId))
                .thenReturn(Optional.of(outlet(outletId, UUID.randomUUID(), UUID.randomUUID())));

        assertOutletUnavailable(() -> service().acceptOrder(orderId, user));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsAcceptanceWhenAssignedKitchenRouteIsUnavailableWithoutMutationEvidence()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = placedOrder(orderId, companyId, brandId, kitchenId);
        CurrentUser user = user(UUID.randomUUID(), companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, companyId))
                .thenReturn(Optional.of(order));
        doThrow(new IllegalArgumentException("Kitchen is unavailable"))
                .when(kitchenAvailability)
                .validate(companyId, brandId, null, kitchenId);

        assertThatThrownBy(() -> service().acceptOrder(orderId, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Kitchen is unavailable");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verify(audits, never()).record(org.mockito.ArgumentMatchers.any());
    }

    private DefaultOrderAcceptanceService service() {
        return new DefaultOrderAcceptanceService(
                orders, histories, outlets, kitchenAvailability, permissions, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static void assertOutletUnavailable(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Order outlet is unavailable");
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "order-manager",
                Set.of("orders.order.accept"), scopes);
    }

    private static Order placedOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = order(id, company, brand, kitchen);
        order.place(Instant.parse("2026-07-14T11:55:00Z"));
        return order;
    }

    private static Order order(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        return order(id, company, brand, null, kitchen);
    }

    private static Order placedOrderWithOutlet(
            UUID id, UUID company, UUID brand, UUID outletId) throws Exception {
        Order order = order(id, company, brand, outletId, null);
        order.place(Instant.parse("2026-07-14T11:55:00Z"));
        return order;
    }

    private static Order order(
            UUID id, UUID company, UUID brand, UUID outletId, UUID kitchen) throws Exception {
        Order order = new Order(company, null, brand, outletId, kitchen, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        return order;
    }

    private static Outlet outlet(UUID id, UUID company, UUID brand) throws Exception {
        Outlet outlet = new Outlet(company, brand, "Outlet", "الفرع", OutletType.PHYSICAL_BRANCH);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(outlet, id);
        return outlet;
    }
}
