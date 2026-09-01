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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultOrderCompletionService implements OrderCompletionService {
    private static final String ORDER_COMPLETE = "orders.order.complete";
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    private final Clock clock;
    private OrderLoyaltyLifecycleService loyalty = OrderLoyaltyLifecycleService.NONE;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderCompletionService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository, PermissionService permissionService,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            AuditService auditService) {
        this(orderRepository, historyRepository, permissionService, kitchenStatusTransitionHook,
                auditService, Clock.systemUTC());
    }

    DefaultOrderCompletionService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository, PermissionService permissionService,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            AuditService auditService, Clock clock) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.historyRepository = Objects.requireNonNull(historyRepository, "historyRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.kitchenStatusTransitionHook = Objects.requireNonNull(
                kitchenStatusTransitionHook, "kitchenStatusTransitionHook is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setLoyalty(OrderLoyaltyLifecycleService loyalty) {
        this.loyalty = Objects.requireNonNull(loyalty, "loyalty is required");
    }

    @Override
    @Transactional
    public OrderTransitionResult completeOrder(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderCompletionService::unavailable);
        requireScope(order, user);

        OrderStatus previous = order.getStatus();
        order.complete();
        order.markUpdated(user.userId());
        orderRepository.save(order);
        Instant changedAt = clock.instant();
        historyRepository.save(new OrderStatusHistory(orderId, previous, OrderStatus.COMPLETED,
                user.userId(), null, changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.COMPLETED.name(), "MANAGEMENT");
        if (order.getKitchenId() != null) kitchenStatusTransitionHook.onTransition(
                new OrderKitchenStatusTransition(orderId, order.getKitchenId(), previous,
                        OrderStatus.COMPLETED, user.userId(), changedAt));
        loyalty.awardForCompletedOrder(order, user.userId());
        return new OrderTransitionResult(orderId, OrderStatus.COMPLETED, changedAt);
    }

    private void requireScope(Order order, CurrentUser user) {
        boolean narrow = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty() || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        RequiredScope scope = null;
        if (order.getKitchenId() != null && user.allowedKitchenIds().contains(order.getKitchenId())) {
            scope = RequiredScope.kitchen(order.getKitchenId());
        } else if (order.getOutletId() != null
                && user.allowedOutletIds().contains(order.getOutletId())) {
            scope = RequiredScope.outlet(order.getOutletId());
        } else if (order.getBrandId() != null
                && user.allowedBrandIds().contains(order.getBrandId())) {
            scope = RequiredScope.brand(order.getBrandId());
        } else if (order.getLegalEntityId() != null
                && user.allowedLegalEntityIds().contains(order.getLegalEntityId())) {
            scope = RequiredScope.legalEntity(order.getLegalEntityId());
        } else if (user.isCeo() || !narrow) {
            scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        }
        if (scope == null) {
            permissionService.require(user, ORDER_COMPLETE,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, ORDER_COMPLETE, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
