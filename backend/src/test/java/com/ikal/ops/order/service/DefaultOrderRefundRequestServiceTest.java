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
class DefaultOrderRefundRequestServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    @Mock private OrderRepository orders;
    @Mock private OrderStatusHistoryRepository histories;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;

    @Test
    void requestsRefundForCompletedOrderAndRecordsEvidence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID actor = UUID.randomUUID();
        Order order = completedOrder(orderId, company, brand, kitchen);
        CurrentUser user = user(actor, company,
                Set.of(new ResolvedScope(ScopeType.KITCHEN, kitchen)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(order));

        OrderTransitionResult result = service().requestRefund(orderId, user);

        assertThat(result).isEqualTo(
                new OrderTransitionResult(orderId, OrderStatus.REFUND_REQUESTED, NOW));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(order.getUpdatedBy()).isEqualTo(actor);
        verify(permissions).require(
                user, "orders.order.refund", RequiredScope.kitchen(kitchen));
        verify(orders).save(order);
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(histories).save(history.capture());
        assertThat(history.getValue().getOrderId()).isEqualTo(orderId);
        assertThat(history.getValue().getFromStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(history.getValue().getToStatus()).isEqualTo(OrderStatus.REFUND_REQUESTED);
        assertThat(history.getValue().getChangedBy()).isEqualTo(actor);
        assertThat(history.getValue().getChangedAt()).isEqualTo(NOW);
        verify(audits).recordOrderStatusChanged(company, null, brand, actor, orderId,
                "COMPLETED", "REFUND_REQUESTED", "MANAGEMENT");
        verify(audits).recordOrderRefundRequested(company, null, brand, actor, orderId,
                "COMPLETED", "MANAGEMENT");
    }

    @Test
    void rejectsOrderThatIsNotCompletedWithoutPersistenceEvidence() throws Exception {
        UUID company = UUID.randomUUID();
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order ready = readyOrder(orderId, company, brand, kitchen);
        CurrentUser user = user(UUID.randomUUID(), company,
                Set.of(new ResolvedScope(ScopeType.BRAND, brand)));
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, company))
                .thenReturn(Optional.of(ready));

        assertThatThrownBy(() -> service().requestRefund(orderId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be COMPLETED");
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
        assertThatThrownBy(() -> service().requestRefund(orderId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        UUID otherId = UUID.randomUUID();
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(otherId, company))
                .thenReturn(Optional.of(completedOrder(
                        otherId, company, UUID.randomUUID(), UUID.randomUUID())));
        assertThatThrownBy(() -> service().requestRefund(otherId, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(orders, never()).save(org.mockito.ArgumentMatchers.any());
        verify(histories, never()).save(org.mockito.ArgumentMatchers.any());
        verifyNoInteractions(audits);
    }

    private DefaultOrderRefundRequestService service() {
        return new DefaultOrderRefundRequestService(orders, histories, permissions, audits,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static CurrentUser user(UUID actor, UUID company, Set<ResolvedScope> scopes) {
        return new CurrentUser(actor, company, "refund-manager",
                Set.of("orders.order.refund"), scopes);
    }

    private static Order completedOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = readyOrder(id, company, brand, kitchen);
        order.complete();
        return order;
    }

    private static Order readyOrder(UUID id, UUID company, UUID brand, UUID kitchen)
            throws Exception {
        Order order = new Order(company, null, brand, null, kitchen, null, UUID.randomUUID(),
                OrderType.PICKUP, new BigDecimal("10.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("10.0000"), "SAR", null);
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(order, id);
        order.place(NOW.minusSeconds(300));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }
}
