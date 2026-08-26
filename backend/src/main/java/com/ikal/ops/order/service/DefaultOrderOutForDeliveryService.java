package com.ikal.ops.order.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultOrderOutForDeliveryService implements OrderOutForDeliveryService {
    private static final String ORDER_MANAGE = "orders.order.manage";
    private final OrderRepository orders;
    private final OrderStatusHistoryRepository histories;
    private final PermissionService permissions;
    private final AuditService audits;
    private final OrderKitchenStatusTransitionHook transitionHook;
    private final Clock clock;

    public DefaultOrderOutForDeliveryService(OrderRepository orders,
            OrderStatusHistoryRepository histories, PermissionService permissions,
            AuditService audits) {
        this(orders, histories, permissions, audits, transition -> { }, Clock.systemUTC());
    }

    @Autowired
    public DefaultOrderOutForDeliveryService(OrderRepository orders,
            OrderStatusHistoryRepository histories, PermissionService permissions,
            AuditService audits, OrderKitchenStatusTransitionHook transitionHook) {
        this(orders, histories, permissions, audits, transitionHook, Clock.systemUTC());
    }

    DefaultOrderOutForDeliveryService(OrderRepository orders,
            OrderStatusHistoryRepository histories, PermissionService permissions,
            AuditService audits, Clock clock) {
        this(orders, histories, permissions, audits, transition -> { }, clock);
    }

    DefaultOrderOutForDeliveryService(OrderRepository orders,
            OrderStatusHistoryRepository histories, PermissionService permissions,
            AuditService audits, OrderKitchenStatusTransitionHook transitionHook, Clock clock) {
        this.orders = Objects.requireNonNull(orders, "orders is required");
        this.histories = Objects.requireNonNull(histories, "histories is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audits = Objects.requireNonNull(audits, "audits is required");
        this.transitionHook = Objects.requireNonNull(transitionHook, "transitionHook is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public OrderTransitionResult markOutForDelivery(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderOutForDeliveryService::unavailable);
        requireScope(order, user);
        OrderStatus previous = order.getStatus();
        order.markOutForDelivery();
        order.markUpdated(user.userId());
        orders.save(order);
        Instant changedAt = clock.instant();
        histories.save(new OrderStatusHistory(orderId, previous,
                OrderStatus.OUT_FOR_DELIVERY, user.userId(), null, changedAt));
        audits.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.OUT_FOR_DELIVERY.name(), "MANAGEMENT");
        if (order.getKitchenId() != null) transitionHook.onTransition(
                new OrderKitchenStatusTransition(orderId, order.getKitchenId(), previous,
                        OrderStatus.OUT_FOR_DELIVERY, user.userId(), changedAt));
        return new OrderTransitionResult(orderId, OrderStatus.OUT_FOR_DELIVERY, changedAt);
    }

    private void requireScope(Order order, CurrentUser user) {
        boolean narrow = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty() || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        RequiredScope scope = null;
        if (order.getKitchenId() != null && user.allowedKitchenIds().contains(order.getKitchenId())) {
            scope = RequiredScope.kitchen(order.getKitchenId());
        } else if (order.getOutletId() != null && user.allowedOutletIds().contains(order.getOutletId())) {
            scope = RequiredScope.outlet(order.getOutletId());
        } else if (user.allowedBrandIds().contains(order.getBrandId())) {
            scope = RequiredScope.brand(order.getBrandId());
        } else if (order.getLegalEntityId() != null
                && user.allowedLegalEntityIds().contains(order.getLegalEntityId())) {
            scope = RequiredScope.legalEntity(order.getLegalEntityId());
        } else if (user.isCeo() || !narrow) {
            scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        }
        if (scope == null) throw unavailable();
        permissions.require(user, ORDER_MANAGE, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
