package com.ikal.ops.payment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.service.CustomerPaymentMethodRegistrar;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPaymentCaptureService implements PaymentCaptureService {
    private static final String PAYMENT_MANAGE = "payment.manage";

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final CustomerPaymentMethodRegistrar paymentMethodRegistrar;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultPaymentCaptureService(PaymentRepository paymentRepository,
            OrderRepository orderRepository, PaymentProviderRegistry providerRegistry,
            PermissionService permissionService, AuditService auditService,
            CustomerPaymentMethodRegistrar paymentMethodRegistrar) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.providerRegistry = Objects.requireNonNull(providerRegistry);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.auditService = Objects.requireNonNull(auditService);
        this.paymentMethodRegistrar = Objects.requireNonNull(paymentMethodRegistrar);
    }

    public DefaultPaymentCaptureService(PaymentRepository paymentRepository,
            OrderRepository orderRepository, PaymentProviderRegistry providerRegistry,
            PermissionService permissionService, AuditService auditService) {
        this(paymentRepository, orderRepository, providerRegistry, permissionService,
                auditService, CustomerPaymentMethodRegistrar.NONE);
    }

    @Override
    @Transactional
    public PaymentVerificationResult markPaymentCaptured(UUID paymentId, CurrentUser user) {
        Objects.requireNonNull(paymentId, "paymentId is required");
        Objects.requireNonNull(user, "user is required");
        Payment payment = paymentRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(paymentId, user.ikalCompanyId())
                .orElseThrow(DefaultPaymentCaptureService::unavailable);
        Order order = orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        payment.getOrderId(), user.ikalCompanyId())
                .orElseThrow(DefaultPaymentCaptureService::unavailable);
        requireScope(order, user);
        if (payment.getStatus() == PaymentStatus.CAPTURED) {
            return new PaymentVerificationResult(paymentId, PaymentStatus.CAPTURED);
        }

        PaymentProvider provider = providerRegistry.require(payment.getProvider());
        ProviderPaymentVerification verification = Objects.requireNonNull(
                provider.verifyPayment(payment.getProviderPaymentId()),
                "provider payment verification is required");
        requireCapturedAndConsistent(payment, verification);
        paymentMethodRegistrar.registerVerified(payment, order, verification, user.userId());
        PaymentStatus previous = payment.getStatus();
        payment.markCaptured();
        payment.markUpdated(user.userId());
        paymentRepository.save(payment);
        auditService.recordPaymentStatusChanged(payment.getIkalCompanyId(),
                order.getLegalEntityId(), order.getBrandId(), user.userId(), order.getId(),
                paymentId, previous.name(), PaymentStatus.CAPTURED.name(),
                "PROVIDER_VERIFICATION", "Provider verified capture");
        return new PaymentVerificationResult(paymentId, PaymentStatus.CAPTURED);
    }

    private static void requireCapturedAndConsistent(
            Payment payment, ProviderPaymentVerification verification) {
        if (verification.status() != PaymentStatus.CAPTURED) {
            throw new IllegalStateException("provider has not verified payment as CAPTURED");
        }
        if (!payment.getProviderPaymentId().equals(verification.providerPaymentId())
                || payment.getAmount().compareTo(verification.amount()) != 0
                || !payment.getCurrency().equalsIgnoreCase(verification.currency())) {
            throw new IllegalStateException("provider payment verification is inconsistent");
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
            permissionService.require(user, PAYMENT_MANAGE,
                    RequiredScope.ikalCompany(user.ikalCompanyId()));
            throw unavailable();
        }
        permissionService.require(user, PAYMENT_MANAGE, scope);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("payment");
    }
}
