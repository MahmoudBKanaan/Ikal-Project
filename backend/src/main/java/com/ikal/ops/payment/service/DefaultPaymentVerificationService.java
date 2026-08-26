package com.ikal.ops.payment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.customer.service.CustomerPaymentMethodRegistrar;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentVerificationResult;
import com.ikal.ops.payment.integration.AuthoritativePaymentStatusVerifier;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPaymentVerificationService implements PaymentVerificationService {
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentProviderRegistry providerRegistry;
    private final AuditService auditService;
    private final CustomerPaymentMethodRegistrar paymentMethodRegistrar;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultPaymentVerificationService(CustomerRepository customerRepository,
            OrderRepository orderRepository, PaymentRepository paymentRepository,
            PaymentProviderRegistry providerRegistry, AuditService auditService,
            CustomerPaymentMethodRegistrar paymentMethodRegistrar) {
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.providerRegistry = Objects.requireNonNull(providerRegistry);
        this.auditService = Objects.requireNonNull(auditService);
        this.paymentMethodRegistrar = Objects.requireNonNull(paymentMethodRegistrar);
    }

    public DefaultPaymentVerificationService(CustomerRepository customerRepository,
            OrderRepository orderRepository, PaymentRepository paymentRepository,
            PaymentProviderRegistry providerRegistry, AuditService auditService) {
        this(customerRepository, orderRepository, paymentRepository, providerRegistry,
                auditService, CustomerPaymentMethodRegistrar.NONE);
    }

    @Override
    @Transactional
    public PaymentVerificationResult verifyPayment(UUID paymentId, CurrentUser user) {
        Objects.requireNonNull(paymentId, "paymentId is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository
                .findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(DefaultPaymentVerificationService::unavailable);
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new IllegalStateException("Customer account is not active");
        }
        Payment payment = paymentRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(paymentId, user.ikalCompanyId())
                .orElseThrow(DefaultPaymentVerificationService::unavailable);
        Order order = orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        payment.getOrderId(), user.ikalCompanyId())
                .filter(candidate -> candidate.belongsToCustomer(customer.getId()))
                .orElseThrow(DefaultPaymentVerificationService::unavailable);

        PaymentProvider provider = providerRegistry.require(payment.getProvider());
        ProviderPaymentVerification verification = Objects.requireNonNull(
                provider.verifyPayment(payment.getProviderPaymentId()),
                "provider payment verification is required");
        AuthoritativePaymentStatusVerifier.fromProviderApi(payment, verification);
        paymentMethodRegistrar.registerVerified(payment, order, verification, user.userId());
        PaymentStatus previous = payment.getStatus();
        if (previous == verification.status()) {
            return new PaymentVerificationResult(paymentId, previous);
        }

        applyVerifiedStatus(payment, verification.status());
        payment.markUpdated(user.userId());
        paymentRepository.save(payment);
        auditService.recordPaymentStatusChanged(user.ikalCompanyId(),
                order.getLegalEntityId(), order.getBrandId(), user.userId(), order.getId(),
                paymentId, previous.name(), payment.getStatus().name(), "API",
                "Provider API verification");
        return new PaymentVerificationResult(paymentId, payment.getStatus());
    }

    private static void applyVerifiedStatus(Payment payment, PaymentStatus status) {
        switch (status) {
            case AUTHORIZED -> payment.markAuthorized();
            case CAPTURED -> payment.markCaptured();
            case FAILED -> payment.markFailed();
            case CANCELLED -> payment.cancel();
            case PARTIALLY_REFUNDED -> payment.markPartiallyRefunded();
            case REFUNDED -> payment.markRefunded();
            case INITIATED -> throw new IllegalStateException(
                    "provider cannot reverse payment to INITIATED");
        }
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("payment");
    }
}
