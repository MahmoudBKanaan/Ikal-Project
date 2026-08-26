package com.ikal.ops.payment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.ManagementPaymentAction;
import com.ikal.ops.payment.dto.ManagementPaymentDetail;
import com.ikal.ops.payment.dto.ManagementPaymentSummary;
import com.ikal.ops.payment.dto.OrderPaymentAggregate;
import com.ikal.ops.payment.dto.PaymentSearchQuery;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.payment.integration.AuthoritativePaymentStatusVerifier;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultManagementPaymentService implements ManagementPaymentService {
    private static final String PAYMENT_READ = "payment.read";
    private static final String PAYMENT_MANAGE = "payment.manage";
    private static final UUID EMPTY_SCOPE_SENTINEL = new UUID(0L, 0L);

    private final PaymentRepository payments;
    private final OrderRepository orders;
    private final PaymentProviderRegistry providers;
    private final PermissionService permissions;
    private final AuditService audits;

    public DefaultManagementPaymentService(PaymentRepository payments, OrderRepository orders,
            PaymentProviderRegistry providers, PermissionService permissions, AuditService audits) {
        this.payments = Objects.requireNonNull(payments);
        this.orders = Objects.requireNonNull(orders);
        this.providers = Objects.requireNonNull(providers);
        this.permissions = Objects.requireNonNull(permissions);
        this.audits = Objects.requireNonNull(audits);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ManagementPaymentSummary> search(
            PaymentSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        Objects.requireNonNull(user, "user is required");
        requireSearchScope(query, user);
        boolean broadAccess = user.isCeo() || !hasNarrowScope(user);
        Page<Payment> result = payments.searchManagementPayments(
                user.ikalCompanyId(), query.orderId(), query.legalEntityId(), query.brandId(),
                query.outletId(), query.kitchenId(), query.status(), query.provider(),
                query.createdFrom(), query.createdTo(), broadAccess,
                nonEmpty(user.allowedLegalEntityIds()), nonEmpty(user.allowedBrandIds()),
                nonEmpty(user.allowedOutletIds()), nonEmpty(user.allowedKitchenIds()),
                query.pagination().toPageable());
        Map<UUID, Order> orderById = orders.findAllByIdInAndIkalCompanyIdAndDeletedAtIsNull(
                        result.getContent().stream().map(Payment::getOrderId).distinct().toList(),
                        user.ikalCompanyId()).stream()
                .collect(Collectors.toMap(Order::getId, Function.identity()));
        return PageResponse.from(result, payment -> ManagementPaymentSummary.from(
                payment, requireOrder(orderById.get(payment.getOrderId()))));
    }

    @Override
    @Transactional(readOnly = true)
    public ManagementPaymentDetail getPayment(UUID paymentId, CurrentUser user) {
        Payment payment = loadPayment(paymentId, user);
        Order order = loadOrder(payment, user);
        authorize(order, user, PAYMENT_READ);
        List<Payment> attempts = payments
                .findAllByOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtAsc(
                        order.getId(), user.ikalCompanyId());
        return new ManagementPaymentDetail(
                ManagementPaymentSummary.from(payment, order), aggregate(order, attempts),
                validActions(payment, order));
    }

    @Override
    @Transactional
    public PaymentVerificationResult verifyPayment(UUID paymentId, CurrentUser user) {
        Payment payment = loadPayment(paymentId, user);
        Order order = loadOrder(payment, user);
        authorize(order, user, PAYMENT_MANAGE);
        PaymentProvider provider = providers.require(payment.getProvider());
        ProviderPaymentVerification verification = Objects.requireNonNull(
                provider.verifyPayment(payment.getProviderPaymentId()),
                "provider payment verification is required");
        AuthoritativePaymentStatusVerifier.fromProviderApi(payment, verification);
        PaymentStatus previous = payment.getStatus();
        if (previous == verification.status()) {
            return new PaymentVerificationResult(payment.getId(), previous);
        }
        applyVerifiedStatus(payment, verification.status());
        payment.markUpdated(user.userId());
        payments.save(payment);
        audits.recordPaymentStatusChanged(payment.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), order.getId(), payment.getId(), previous.name(),
                payment.getStatus().name(), "PROVIDER_VERIFICATION",
                "Management provider verification");
        return new PaymentVerificationResult(payment.getId(), payment.getStatus());
    }

    @Override
    @Transactional
    public ManagementPaymentSummary retryPayment(UUID paymentId, CurrentUser user) {
        Payment failed = loadPayment(paymentId, user);
        Order order = loadOrder(failed, user);
        authorize(order, user, PAYMENT_MANAGE);
        if (failed.getStatus() != PaymentStatus.FAILED
                && failed.getStatus() != PaymentStatus.CANCELLED) {
            throw new IllegalStateException("payment cannot be retried from " + failed.getStatus());
        }
        Payment retry = new Payment(
                failed.getIkalCompanyId(),
                failed.getOrderId(),
                failed.getMethod(),
                failed.getAmount(),
                failed.getCurrency(),
                failed.getProvider(),
                null,
                "retry-of-" + failed.getId());
        retry.markCreated(user.userId());
        Payment persisted = payments.saveAndFlush(retry);
        PaymentProvider provider = providers.require(failed.getProvider());
        var intent = Objects.requireNonNull(
                provider.createPaymentIntent(new com.ikal.ops.payment.integration.ProviderPaymentIntentRequest(
                        persisted.getId(), order.getId(), failed.getAmount(),
                        failed.getCurrency(), failed.getMethod(),
                        java.net.URI.create("https://ikal.local/dev/payments/return"))),
                "provider payment intent result is required");
        persisted.updateProviderReferences(intent.providerPaymentId(), intent.providerReference());
        payments.save(persisted);
        audits.recordPaymentStatusChanged(persisted.getIkalCompanyId(), order.getLegalEntityId(),
                order.getBrandId(), user.userId(), order.getId(), persisted.getId(),
                PaymentStatus.INITIATED.name(), PaymentStatus.INITIATED.name(), "API",
                "Management payment retry");
        return ManagementPaymentSummary.from(persisted, order);
    }

    private static void applyVerifiedStatus(Payment payment, PaymentStatus target) {
        PaymentStatus current = payment.getStatus();
        if (current == PaymentStatus.INITIATED && target == PaymentStatus.CAPTURED) {
            payment.markAuthorized();
            payment.markCaptured();
        } else if (current == PaymentStatus.INITIATED && target == PaymentStatus.AUTHORIZED) {
            payment.markAuthorized();
        } else if (current == PaymentStatus.AUTHORIZED && target == PaymentStatus.CAPTURED) {
            payment.markCaptured();
        } else if ((current == PaymentStatus.INITIATED || current == PaymentStatus.AUTHORIZED)
                && target == PaymentStatus.FAILED) {
            payment.markFailed();
        } else if ((current == PaymentStatus.INITIATED || current == PaymentStatus.AUTHORIZED)
                && target == PaymentStatus.CANCELLED) {
            payment.cancel();
        } else if (current == PaymentStatus.CAPTURED
                && target == PaymentStatus.PARTIALLY_REFUNDED) {
            payment.markPartiallyRefunded();
        } else if ((current == PaymentStatus.CAPTURED
                || current == PaymentStatus.PARTIALLY_REFUNDED)
                && target == PaymentStatus.REFUNDED) {
            payment.markRefunded();
        } else {
            throw new IllegalStateException(
                    "provider payment transition is invalid: " + current + " -> " + target);
        }
    }

    private static OrderPaymentAggregate aggregate(Order order, List<Payment> attempts) {
        Map<PaymentStatus, Long> counts = new EnumMap<>(PaymentStatus.class);
        BigDecimal attempted = BigDecimal.ZERO;
        BigDecimal captured = BigDecimal.ZERO;
        BigDecimal fullyRefunded = BigDecimal.ZERO;
        String currency = order.getCurrency();
        for (Payment attempt : attempts) {
            if (!currency.equalsIgnoreCase(attempt.getCurrency())) {
                throw new IllegalStateException("order payment currencies are inconsistent");
            }
            counts.merge(attempt.getStatus(), 1L, Long::sum);
            attempted = attempted.add(attempt.getAmount());
            if (attempt.getStatus() == PaymentStatus.CAPTURED
                    || attempt.getStatus() == PaymentStatus.PARTIALLY_REFUNDED
                    || attempt.getStatus() == PaymentStatus.REFUNDED) {
                captured = captured.add(attempt.getAmount());
            }
            if (attempt.getStatus() == PaymentStatus.REFUNDED) {
                fullyRefunded = fullyRefunded.add(attempt.getAmount());
            }
        }
        Payment latest = attempts.isEmpty() ? null : attempts.get(attempts.size() - 1);
        boolean reconciliationRequired = attempts.stream().anyMatch(attempt ->
                attempt.getStatus() == PaymentStatus.INITIATED
                        || attempt.getStatus() == PaymentStatus.AUTHORIZED
                        || attempt.getStatus() == PaymentStatus.FAILED
                        || attempt.getStatus() == PaymentStatus.PARTIALLY_REFUNDED);
        return new OrderPaymentAggregate(order.getId(), attempts.size(), counts,
                attempted.toPlainString(), captured.toPlainString(), fullyRefunded.toPlainString(),
                currency, latest == null ? null : latest.getId(),
                latest == null ? null : latest.getStatus(), reconciliationRequired);
    }

    private static List<ManagementPaymentAction> validActions(Payment payment, Order order) {
        List<ManagementPaymentAction> actions = new ArrayList<>();
        if (payment.getProviderPaymentId() != null
                && payment.getStatus() != PaymentStatus.CANCELLED
                && payment.getStatus() != PaymentStatus.REFUNDED) {
            actions.add(ManagementPaymentAction.VERIFY);
        }
        if (payment.getStatus() == PaymentStatus.INITIATED
                || payment.getStatus() == PaymentStatus.AUTHORIZED) {
            actions.add(ManagementPaymentAction.MARK_FAILED);
        }
        if (order.getStatus() == OrderStatus.REFUND_REQUESTED
                && (payment.getStatus() == PaymentStatus.CAPTURED
                        || payment.getStatus() == PaymentStatus.PARTIALLY_REFUNDED)) {
            actions.add(ManagementPaymentAction.REFUND);
        }
        if (payment.getStatus() == PaymentStatus.FAILED
                || payment.getStatus() == PaymentStatus.CANCELLED) {
            actions.add(ManagementPaymentAction.RETRY);
        }
        return actions;
    }

    private void requireSearchScope(PaymentSearchQuery query, CurrentUser user) {
        if (query.orderId() != null) {
            Order order = orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                            query.orderId(), user.ikalCompanyId())
                    .orElseThrow(DefaultManagementPaymentService::unavailable);
            authorize(order, user, PAYMENT_READ);
        } else if (query.kitchenId() != null) {
            permissions.require(user, PAYMENT_READ, RequiredScope.kitchen(query.kitchenId()));
        } else if (query.outletId() != null) {
            permissions.require(user, PAYMENT_READ, RequiredScope.outlet(query.outletId()));
        } else if (query.brandId() != null) {
            permissions.require(user, PAYMENT_READ, RequiredScope.brand(query.brandId()));
        } else if (query.legalEntityId() != null) {
            permissions.require(user, PAYMENT_READ,
                    RequiredScope.legalEntity(query.legalEntityId()));
        } else {
            permissions.require(user, PAYMENT_READ,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
        }
    }

    private Payment loadPayment(UUID paymentId, CurrentUser user) {
        Objects.requireNonNull(paymentId, "paymentId is required");
        Objects.requireNonNull(user, "user is required");
        return payments.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        paymentId, user.ikalCompanyId())
                .orElseThrow(DefaultManagementPaymentService::unavailable);
    }

    private Order loadOrder(Payment payment, CurrentUser user) {
        return orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        payment.getOrderId(), user.ikalCompanyId())
                .orElseThrow(DefaultManagementPaymentService::unavailable);
    }

    private void authorize(Order order, CurrentUser user, String permission) {
        RequiredScope scope = resolvedScope(order, user);
        if (scope == null) {
            permissions.require(user, permission,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissions.require(user, permission, scope);
    }

    private static RequiredScope resolvedScope(Order order, CurrentUser user) {
        if (order.getKitchenId() != null && user.allowedKitchenIds().contains(order.getKitchenId())) {
            return RequiredScope.kitchen(order.getKitchenId());
        }
        if (order.getOutletId() != null && user.allowedOutletIds().contains(order.getOutletId())) {
            return RequiredScope.outlet(order.getOutletId());
        }
        if (order.getBrandId() != null && user.allowedBrandIds().contains(order.getBrandId())) {
            return RequiredScope.brand(order.getBrandId());
        }
        if (order.getLegalEntityId() != null
                && user.allowedLegalEntityIds().contains(order.getLegalEntityId())) {
            return RequiredScope.legalEntity(order.getLegalEntityId());
        }
        return user.isCeo() || !hasNarrowScope(user)
                ? RequiredScope.ikalCompany(user.ikalCompanyId()) : null;
    }

    private static boolean hasNarrowScope(CurrentUser user) {
        return !user.allowedLegalEntityIds().isEmpty() || !user.allowedBrandIds().isEmpty()
                || !user.allowedOutletIds().isEmpty() || !user.allowedKitchenIds().isEmpty();
    }

    private static Set<UUID> nonEmpty(Set<UUID> values) {
        return values.isEmpty() ? Set.of(EMPTY_SCOPE_SENTINEL) : values;
    }

    private static Order requireOrder(Order order) {
        if (order == null) throw unavailable();
        return order;
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("payment");
    }
}
