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
public class DefaultOrderPreparingService implements OrderPreparingService {
    private static final String ORDER_MANAGE = "orders.order.manage";

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    private final OrderPreparationTimingService preparationTiming;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderPreparingService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            PermissionService permissionService,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            OrderPreparationTimingService preparationTiming,
            AuditService auditService) {
        this(orderRepository, historyRepository, permissionService, kitchenStatusTransitionHook,
                preparationTiming, auditService,
                Clock.systemUTC());
    }

    DefaultOrderPreparingService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            PermissionService permissionService,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            AuditService auditService,
            Clock clock) {
        this(orderRepository, historyRepository, permissionService, kitchenStatusTransitionHook,
                null, auditService, clock);
    }

    DefaultOrderPreparingService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            PermissionService permissionService,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            OrderPreparationTimingService preparationTiming,
            AuditService auditService,
            Clock clock) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.historyRepository = Objects.requireNonNull(
                historyRepository, "historyRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.kitchenStatusTransitionHook = Objects.requireNonNull(
                kitchenStatusTransitionHook, "kitchenStatusTransitionHook is required");
        this.preparationTiming = preparationTiming;
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public OrderTransitionResult markPreparing(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderPreparingService::unavailable);
        requireScope(order, user);

        OrderStatus previous = order.getStatus();
        Instant changedAt = clock.instant();
        int duration = preparationTiming == null
                ? 0 : preparationTiming.longestPreparationMinutes(orderId);
        order.markPreparing(changedAt, duration);
        order.markUpdated(user.userId());
        orderRepository.save(order);
        historyRepository.save(new OrderStatusHistory(orderId, previous,
                OrderStatus.PREPARING, user.userId(), null, changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.PREPARING.name(), "MANAGEMENT");
        if (order.getKitchenId() != null) kitchenStatusTransitionHook.onTransition(
                new OrderKitchenStatusTransition(orderId, order.getKitchenId(), previous,
                        OrderStatus.PREPARING, user.userId(), changedAt));
        return new OrderTransitionResult(orderId, OrderStatus.PREPARING, changedAt);
    }

    private void requireScope(Order order, CurrentUser user) {
        boolean narrow = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty()
                || !user.allowedOutletIds().isEmpty()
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
            permissionService.require(user, ORDER_MANAGE,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, ORDER_MANAGE, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
