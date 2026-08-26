package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
class DefaultOrderCancellationServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;
    @Mock private OfferRedemptionLifecycleService offerRedemptions;

    @Test
    void cancelsAcceptedOrderAndRecordsActualPreviousStatus() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Order order = acceptedOrder(orderId, company, brand, kitchen);
        CurrentUser user = user(actor, company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().cancelOrder(orderId, user);

        assertThat(result).isEqualTo(
                new OrderTransitionResult(orderId, OrderStatus.CANCELLED, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getUpdatedBy()).isEqualTo(actor);
        verify(permissions).require(
                user, "orders.order.cancel", RequiredScope.kitchen(kitchen));
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actor);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);
        verify(audits).recordOrderStatusChanged(company, null, brand, actor, orderId,
                "ACCEPTED", "CANCELLED", "MANAGEMENT");
        verify(audits).recordOrderCancelled(company, null, brand, actor, orderId,
                "ACCEPTED", "Management cancellation");
    }

    @Test
    void reversesOfferRedemptionsWhenAnOrderIsCancelled() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = acceptedOrder(orderId, company, brand, kitchen);
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));
        DefaultOrderCancellationService cancellations = new DefaultOrderCancellationService(
                orders, histories, permissions, audits, offerRedemptions,
                Clock.fixed(NOW, ZoneOffset.UTC));

        cancellations.cancelOrder(orderId, user);

        verify(offerRedemptions).reverseForOrder(orderId);
    }

    @Test
    void alsoSupportsDraftAndPlacedCancellation() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, brand)));
        UUID draftId = UUID.randomUUID();
        Order draft = order(draftId, company, brand, null);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(draftId, company))
                .thenReturn(Optional.of(draft));
        assertThat(service().cancelOrder(draftId, user).status()).isEqualTo(OrderStatus.CANCELLED);

        UUID placedId = UUID.randomUUID();
        Order placed = order(placedId, company, brand, null);
        placed.place(NOW.minusSeconds(60));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(placedId, company))
                .thenReturn(Optional.of(placed));
        assertThat(service().cancelOrder(placedId, user).status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void rejectsFulfillmentStateWithoutPersistenceEvidence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order order = acceptedOrder(orderId, company, brand, kitchen);
        order.sendToKitchen();
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service().cancelOrder(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order cannot cancel from SENT_TO_KITCHEN");
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    @Test
    void safelyRejectsMissingAndOutOfScopeOrders() throws Exception {
        UUID company = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, UUID.randomUUID())));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service().cancelOrder(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        UUID otherId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(otherId, company))
                .thenReturn(Optional.of(order(otherId, company, UUID.randomUUID(), null)));
        assertThatThrownBy(() -> service().cancelOrder(otherId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    private DefaultOrderCancellationService service() {
        return new DefaultOrderCancellationService(orders, histories, permissions, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "order-manager",
                Set.of("orders.order.cancel"), scopes);
    }

    private static Order acceptedOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = order(id, company, brand, kitchen);
        order.place(NOW.minusSeconds(120));
        order.accept();
        return order;
    }

    private static Order order(UUID id, UUID company, UUID brand, UUID kitchen) throws Exception {
        Order order = new Order(company, null, brand, null, kitchen, null, UUID.randomUUID(),
                OrderType.PICKUP, new BigDecimal("10.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        return order;
    }
}
