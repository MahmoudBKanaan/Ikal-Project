package com.ikal.ops.order.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.repository.OutletRepository;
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
public class DefaultOrderAcceptanceService implements OrderAcceptanceService {
    private static final String ORDER_ACCEPT = "orders.order.accept";

    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final OutletRepository outletRepository;
    private final OrderKitchenAvailabilityValidator kitchenAvailabilityValidator;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final AcceptedOrderAutomation acceptedOrderAutomation;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultOrderAcceptanceService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OutletRepository outletRepository,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            PermissionService permissionService,
            AuditService auditService,
            AcceptedOrderAutomation acceptedOrderAutomation) {
        this(orderRepository, historyRepository, outletRepository, kitchenAvailabilityValidator,
                permissionService, auditService, acceptedOrderAutomation, Clock.systemUTC());
    }

    DefaultOrderAcceptanceService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OutletRepository outletRepository,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            PermissionService permissionService,
            AuditService auditService,
            Clock clock) {
        this(orderRepository, historyRepository, outletRepository, kitchenAvailabilityValidator,
                permissionService, auditService, null, clock);
    }

    DefaultOrderAcceptanceService(OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            OutletRepository outletRepository,
            OrderKitchenAvailabilityValidator kitchenAvailabilityValidator,
            PermissionService permissionService,
            AuditService auditService,
            AcceptedOrderAutomation acceptedOrderAutomation,
            Clock clock) {
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.historyRepository = Objects.requireNonNull(
                historyRepository, "historyRepository is required");
        this.outletRepository = Objects.requireNonNull(
                outletRepository, "outletRepository is required");
        this.kitchenAvailabilityValidator = Objects.requireNonNull(
                kitchenAvailabilityValidator, "kitchenAvailabilityValidator is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.acceptedOrderAutomation = acceptedOrderAutomation;
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public OrderTransitionResult acceptOrder(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .orElseThrow(DefaultOrderAcceptanceService::unavailable);
        requireScope(order, user);
        requireActiveOutlet(order);
        kitchenAvailabilityValidator.validate(
                order.getIkalCompanyId(), order.getBrandId(),
                order.getOutletId(), order.getKitchenId());

        OrderStatus previous = order.getStatus();
        order.accept();
        order.markUpdated(user.userId());
        orderRepository.save(order);
        Instant changedAt = clock.instant();
        historyRepository.save(new OrderStatusHistory(orderId, previous,
                OrderStatus.ACCEPTED, user.userId(), null, changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.ACCEPTED.name(), "MANAGEMENT");
        if (acceptedOrderAutomation != null) {
            return acceptedOrderAutomation.start(orderId, user);
        }
        return new OrderTransitionResult(orderId, OrderStatus.ACCEPTED, changedAt);
    }

    private void requireActiveOutlet(Order order) {
        if (order.getOutletId() == null) {
            return;
        }
        Outlet outlet = outletRepository.findAccessibleById(order.getOutletId())
                .orElseThrow(DefaultOrderAcceptanceService::outletUnavailable);
        if (outlet.getStatus() != OutletStatus.ACTIVE
                || !outlet.getIkalCompanyId().equals(order.getIkalCompanyId())
                || !outlet.getBrandId().equals(order.getBrandId())) {
            throw outletUnavailable();
        }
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
            permissionService.require(user, ORDER_ACCEPT,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, ORDER_ACCEPT, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("order");
    }

    private static IllegalArgumentException outletUnavailable() {
        return new IllegalArgumentException("Order outlet is unavailable");
    }
}
