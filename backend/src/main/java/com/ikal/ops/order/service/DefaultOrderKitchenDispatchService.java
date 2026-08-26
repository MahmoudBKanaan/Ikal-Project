package com.ikal.ops.order.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderItemRepository;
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
public class DefaultOrderKitchenDispatchService implements OrderKitchenDispatchService {
    private static final String ORDER_MANAGE = "orders.order.manage";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OrderOutletAvailabilityValidator outletAvailabilityValidator;
    private final OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    private final OrderKitchenStatusTransitionHook kitchenStatusTransitionHook;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderKitchenDispatchService(OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderStatusHistoryRepository historyRepository,
            OrderOutletAvailabilityValidator outletAvailabilityValidator,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            PermissionService permissionService,
            AuditService auditService) {
        this(orderRepository, orderItemRepository, historyRepository, outletAvailabilityValidator,
                kitchenAvailabilityValidator, kitchenStatusTransitionHook,
                permissionService, auditService,
                Clock.systemUTC());
    }

    DefaultOrderKitchenDispatchService(OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderStatusHistoryRepository historyRepository,
            OrderOutletAvailabilityValidator outletAvailabilityValidator,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            PermissionService permissionService,
            AuditService auditService,
            Clock clock) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.orderItemRepository = orderItemRepository;
        this.historyRepository = Objects.requireNonNull(
                historyRepository, "historyRepository is required");
        this.outletAvailabilityValidator = Objects.requireNonNull(
                outletAvailabilityValidator, "outletAvailabilityValidator is required");
        this.kitchenAvailabilityValidator = Objects.requireNonNull(
                kitchenAvailabilityValidator, "kitchenAvailabilityValidator is required");
        this.kitchenStatusTransitionHook = Objects.requireNonNull(
                kitchenStatusTransitionHook, "kitchenStatusTransitionHook is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    DefaultOrderKitchenDispatchService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OrderOutletAvailabilityValidator outletAvailabilityValidator,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            OrderKitchenStatusTransitionHook kitchenStatusTransitionHook,
            PermissionService permissionService, AuditService auditService, Clock clock) {
        this(orderRepository, null, historyRepository, outletAvailabilityValidator,
                kitchenAvailabilityValidator, kitchenStatusTransitionHook,
                permissionService, auditService, clock);
    }

    @Override
    @Transactional
    public OrderTransitionResult sendToKitchen(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderKitchenDispatchService::unavailable);
        requireScope(order, user);

        OrderStatus previous = order.getStatus();
        if (previous == OrderStatus.ACCEPTED) {
            outletAvailabilityValidator.validateRouting(order.getIkalCompanyId(),
                    order.getBrandId(), order.getOutletId());
            java.util.List<UUID> kitchenIds = kitchenIds(order);
            if (kitchenIds.isEmpty()) {
                throw new IllegalStateException("kitchenId is required");
            }
            for (UUID kitchenId : kitchenIds) {
                kitchenAvailabilityValidator.validate(order.getIkalCompanyId(), order.getBrandId(),
                        order.getOutletId(), kitchenId);
            }
        }
        order.sendToKitchen();
        order.markUpdated(user.userId());
        orderRepository.save(order);
        Instant changedAt = clock.instant();
        historyRepository.save(new OrderStatusHistory(orderId, previous,
                OrderStatus.SENT_TO_KITCHEN, user.userId(), null, changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.SENT_TO_KITCHEN.name(), "MANAGEMENT");
        for (UUID kitchenId : kitchenIds(order)) {
            kitchenStatusTransitionHook.onTransition(new OrderKitchenStatusTransition(orderId,
                    kitchenId, previous, OrderStatus.SENT_TO_KITCHEN,
                    user.userId(), changedAt));
        }
        return new OrderTransitionResult(orderId, OrderStatus.SENT_TO_KITCHEN, changedAt);
    }

    private void requireScope(Order order, CurrentUser user) {
        boolean narrow = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty()
                || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        RequiredScope scope = null;
        UUID allowedOrderKitchen = kitchenIds(order).stream()
                .filter(user.allowedKitchenIds()::contains).findFirst().orElse(null);
        if (allowedOrderKitchen != null) {
            scope = RequiredScope.kitchen(allowedOrderKitchen);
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

    private java.util.List<UUID> kitchenIds(Order order) {
        if (orderItemRepository != null) {
            return orderItemRepository.findDistinctKitchenIdsByOrderId(order.getId());
        }
        return order.getKitchenId() == null ? java.util.List.of() : java.util.List.of(order.getKitchenId());
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
