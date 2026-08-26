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
public class DefaultOrderRefundRequestService implements OrderRefundRequestService {
    private static final String ORDER_REFUND = "orders.order.refund";
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderRefundRequestService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository, PermissionService permissionService,
            AuditService auditService) {
        this(orderRepository, historyRepository, permissionService, auditService, Clock.systemUTC());
    }

    DefaultOrderRefundRequestService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository, PermissionService permissionService,
            AuditService auditService, Clock clock) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.historyRepository = Objects.requireNonNull(historyRepository, "historyRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public OrderTransitionResult requestRefund(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderRefundRequestService::unavailable);
        requireScope(order, user);

        OrderStatus previous = order.getStatus();
        order.requestRefund();
        order.markUpdated(user.userId());
        orderRepository.save(order);
        Instant changedAt = clock.instant();
        historyRepository.save(new OrderStatusHistory(orderId, previous,
                OrderStatus.REFUND_REQUESTED, user.userId(), null, changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.REFUND_REQUESTED.name(), "MANAGEMENT");
        auditService.recordOrderRefundRequested(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(), "MANAGEMENT");
        return new OrderTransitionResult(orderId, OrderStatus.REFUND_REQUESTED, changedAt);
    }

    @Override
    @Transactional
    public OrderTransitionResult rejectRefund(UUID orderId, String reason, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason is required");
        }
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderRefundRequestService::unavailable);
        requireRejectScope(order, user);
        OrderStatus previous = order.getStatus();
        order.rejectRefundRequest();
        order.markUpdated(user.userId());
        orderRepository.save(order);
        Instant changedAt = clock.instant();
        historyRepository.save(new OrderStatusHistory(orderId, previous, OrderStatus.COMPLETED,
                user.userId(), reason.trim(), changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.COMPLETED.name(), "MANAGEMENT");
        return new OrderTransitionResult(orderId, OrderStatus.COMPLETED, changedAt);
    }

    private void requireRejectScope(Order order, CurrentUser user) {
        requireScopedPermission(order, user, "orders.refund.approve");
    }

    private void requireScope(Order order, CurrentUser user) {
        requireScopedPermission(order, user, ORDER_REFUND);
    }

    private void requireScopedPermission(Order order, CurrentUser user, String permission) {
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
            permissionService.require(user, permission,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, permission, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }
}
