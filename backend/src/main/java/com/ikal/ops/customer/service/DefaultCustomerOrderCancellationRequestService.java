package com.ikal.ops.customer.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.order.service.OfferRedemptionLifecycleService;
import com.ikal.ops.order.service.OrderLoyaltyLifecycleService;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerOrderCancellationRequestService
        implements CustomerOrderCancellationRequestService {
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final AuditService auditService;
    private final OfferRedemptionLifecycleService offerRedemptions;
    private final Clock clock;
    private OrderLoyaltyLifecycleService loyalty = OrderLoyaltyLifecycleService.NONE;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultCustomerOrderCancellationRequestService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            AuditService auditService, OfferRedemptionLifecycleService offerRedemptions) {
        this(customerRepository, orderRepository, historyRepository, auditService,
                offerRedemptions, Clock.systemUTC());
    }

    public DefaultCustomerOrderCancellationRequestService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            AuditService auditService) {
        this(customerRepository, orderRepository, historyRepository, auditService,
                OfferRedemptionLifecycleService.NONE, Clock.systemUTC());
    }

    DefaultCustomerOrderCancellationRequestService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            AuditService auditService, Clock clock) {
        this(customerRepository, orderRepository, historyRepository, auditService,
                OfferRedemptionLifecycleService.NONE, clock);
    }

    DefaultCustomerOrderCancellationRequestService(CustomerRepository customerRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            AuditService auditService, OfferRedemptionLifecycleService offerRedemptions,
            Clock clock) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.orderRepository = Objects.requireNonNull(orderRepository, "orderRepository is required");
        this.historyRepository = Objects.requireNonNull(historyRepository, "historyRepository is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.offerRedemptions = Objects.requireNonNull(offerRedemptions, "offerRedemptions is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setLoyalty(OrderLoyaltyLifecycleService loyalty) {
        this.loyalty = Objects.requireNonNull(loyalty, "loyalty is required");
    }

    @Override
    @Transactional
    public OrderTransitionResult requestCancellation(UUID orderId, CurrentUser user) {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("order"));
        Order order = orderRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId, user.ikalCompanyId())
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("order"));

        OrderStatus previous = order.getStatus();
        order.cancel();
        order.markUpdated(user.userId());
        orderRepository.save(order);
        offerRedemptions.reverseForOrder(orderId);
        loyalty.voidForCancelledOrder(order, user.userId());
        Instant changedAt = clock.instant();
        historyRepository.save(new OrderStatusHistory(orderId, previous, OrderStatus.CANCELLED,
                user.userId(), "CUSTOMER_REQUEST", changedAt));
        auditService.recordOrderStatusChanged(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                OrderStatus.CANCELLED.name(), "CUSTOMER_REQUEST");
        auditService.recordOrderCancelled(order.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), orderId, previous.name(),
                "Customer requested cancellation");
        return new OrderTransitionResult(orderId, OrderStatus.CANCELLED, changedAt);
    }
}
