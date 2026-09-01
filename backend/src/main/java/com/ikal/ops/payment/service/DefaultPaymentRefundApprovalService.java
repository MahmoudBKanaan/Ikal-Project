package com.ikal.ops.payment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderStatusHistory;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.repository.OrderStatusHistoryRepository;
import com.ikal.ops.order.service.OfferRedemptionLifecycleService;
import com.ikal.ops.order.service.OrderLoyaltyLifecycleService;
import com.ikal.ops.payment.command.ApprovePaymentRefundCommand;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentRefundApprovalResult;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderRefundRequest;
import com.ikal.ops.payment.integration.ProviderRefundResult;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPaymentRefundApprovalService implements PaymentRefundApprovalService {
    private static final String REFUND_APPROVE = "payment.manage";

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final OfferRedemptionLifecycleService offerRedemptions;
    private final Clock clock;
    private OrderLoyaltyLifecycleService loyalty = OrderLoyaltyLifecycleService.NONE;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultPaymentRefundApprovalService(PaymentRepository paymentRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            PaymentProviderRegistry providerRegistry, PermissionService permissionService,
            AuditService auditService, OfferRedemptionLifecycleService offerRedemptions) {
        this(paymentRepository, orderRepository, historyRepository, providerRegistry,
                permissionService, auditService, offerRedemptions, Clock.systemUTC());
    }

    public DefaultPaymentRefundApprovalService(PaymentRepository paymentRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            PaymentProviderRegistry providerRegistry, PermissionService permissionService,
            AuditService auditService) {
        this(paymentRepository, orderRepository, historyRepository, providerRegistry,
                permissionService, auditService, OfferRedemptionLifecycleService.NONE,
                Clock.systemUTC());
    }

    DefaultPaymentRefundApprovalService(PaymentRepository paymentRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            PaymentProviderRegistry providerRegistry, PermissionService permissionService,
            AuditService auditService, Clock clock) {
        this(paymentRepository, orderRepository, historyRepository, providerRegistry,
                permissionService, auditService, OfferRedemptionLifecycleService.NONE, clock);
    }

    DefaultPaymentRefundApprovalService(PaymentRepository paymentRepository,
            OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
            PaymentProviderRegistry providerRegistry, PermissionService permissionService,
            AuditService auditService, OfferRedemptionLifecycleService offerRedemptions,
            Clock clock) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.historyRepository = Objects.requireNonNull(historyRepository);
        this.providerRegistry = Objects.requireNonNull(providerRegistry);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.auditService = Objects.requireNonNull(auditService);
        this.offerRedemptions = Objects.requireNonNull(offerRedemptions);
        this.clock = Objects.requireNonNull(clock);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setLoyalty(OrderLoyaltyLifecycleService loyalty) {
        this.loyalty = Objects.requireNonNull(loyalty, "loyalty is required");
    }

    @Override
    @Transactional
    public PaymentRefundApprovalResult approveRefund(
            ApprovePaymentRefundCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        Payment payment = paymentRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        command.paymentId(), user.ikalCompanyId())
                .orElseThrow(DefaultPaymentRefundApprovalService::unavailable);
        if (payment.getStatus() != PaymentStatus.CAPTURED
                && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new IllegalStateException("payment is not refundable");
        }
        if (command.amount().compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("refund amount exceeds captured payment amount");
        }
        Order order = orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        payment.getOrderId(), user.ikalCompanyId())
                .orElseThrow(DefaultPaymentRefundApprovalService::unavailable);
        if (order.getStatus() != OrderStatus.REFUND_REQUESTED) {
            throw new IllegalStateException("order does not have a pending refund request");
        }
        requireScope(order, user);

        PaymentProvider provider = providerRegistry.require(payment.getProvider());
        ProviderRefundResult providerResult = Objects.requireNonNull(provider.requestRefund(
                new ProviderRefundRequest(payment.getId(), payment.getProviderPaymentId(),
                        command.amount(), payment.getCurrency(), command.idempotencyKey())),
                "provider refund result is required");
        requireConsistent(command, payment, providerResult);
        auditService.recordRefundAction(payment.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), order.getId(), payment.getId(), "APPROVED",
                command.amount(), payment.getCurrency(), command.reason());
        auditService.recordRefundAction(payment.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), order.getId(), payment.getId(),
                "SUBMITTED_TO_PROVIDER", command.amount(), payment.getCurrency(),
                "Approved refund submitted to payment provider");
        PaymentStatus previousPaymentStatus = payment.getStatus();
        if (providerResult.status() == PaymentStatus.PARTIALLY_REFUNDED) {
            if (payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
                payment.markPartiallyRefunded();
            }
        } else {
            payment.markRefunded();
        }
        payment.markUpdated(user.userId());
        paymentRepository.save(payment);

        auditService.recordRefundAction(payment.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), order.getId(), payment.getId(), "COMPLETED",
                providerResult.refundedAmount(), providerResult.currency(),
                "Payment provider confirmed refund completion");
        if (previousPaymentStatus != payment.getStatus()) {
            auditService.recordPaymentStatusChanged(payment.getIkalCompanyId(),
                    order.getLegalEntityId(), order.getBrandId(), user.userId(), order.getId(),
                    payment.getId(), previousPaymentStatus.name(), payment.getStatus().name(),
                    "PROVIDER_VERIFICATION", "Provider completed approved refund");
        }
        if (payment.getStatus() == PaymentStatus.REFUNDED) {
            Instant changedAt = clock.instant();
            order.markRefunded();
            order.markUpdated(user.userId());
            orderRepository.save(order);
            offerRedemptions.reverseForOrder(order.getId());
            historyRepository.save(new OrderStatusHistory(order.getId(),
                    OrderStatus.REFUND_REQUESTED, OrderStatus.REFUNDED,
                    user.userId(), "Approved payment refund", changedAt));
            auditService.recordOrderStatusChanged(order.getIkalCompanyId(),
                    order.getLegalEntityId(), order.getBrandId(), user.userId(), order.getId(),
                    OrderStatus.REFUND_REQUESTED.name(), OrderStatus.REFUNDED.name(), "MANAGEMENT");
        }
        loyalty.reverseForRefund(order, providerResult.refundedAmount(),
                payment.getStatus() == PaymentStatus.REFUNDED,
                providerResult.providerRefundId(), user.userId());
        return new PaymentRefundApprovalResult(payment.getId(),
                providerResult.providerRefundId(), payment.getStatus(),
                providerResult.refundedAmount(), providerResult.currency());
    }

    private static void requireConsistent(ApprovePaymentRefundCommand command,
            Payment payment, ProviderRefundResult result) {
        if (command.amount().compareTo(result.refundedAmount()) != 0
                || !payment.getCurrency().equalsIgnoreCase(result.currency())) {
            throw new IllegalStateException("provider refund result is inconsistent");
        }
    }

    private void requireScope(Order order, CurrentUser user) {
        boolean narrow = !user.allowedLegalEntityIds().isEmpty()
                || !user.allowedBrandIds().isEmpty() || !user.allowedOutletIds().isEmpty()
                || !user.allowedKitchenIds().isEmpty();
        RequiredScope scope = null;
        if (order.getKitchenId() != null
                && user.allowedKitchenIds().contains(order.getKitchenId())) {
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
            permissionService.require(user, REFUND_APPROVE,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, REFUND_APPROVE, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("payment");
    }
}
