package com.ikal.ops.payment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.service.CustomerPaymentMethodRegistrar;
import com.ikal.ops.integration.dto.InboxDeduplicationResult;
import com.ikal.ops.integration.service.InboxEventDeduplicationService;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentWebhookResult;
import com.ikal.ops.payment.integration.AuthoritativePaymentStatusVerifier;
import com.ikal.ops.payment.integration.PaymentProvider;
import com.ikal.ops.payment.integration.PaymentProviderRegistry;
import com.ikal.ops.payment.integration.ProviderPaymentVerification;
import com.ikal.ops.payment.integration.ProviderWebhookRequest;
import com.ikal.ops.payment.integration.VerifiedProviderWebhook;
import com.ikal.ops.payment.repository.PaymentRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPaymentWebhookService implements PaymentWebhookService {
    private final PaymentProviderRegistry providerRegistry;
    private final InboxEventDeduplicationService inboxDeduplicationService;
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final AuditService auditService;
    private final CustomerPaymentMethodRegistrar paymentMethodRegistrar;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultPaymentWebhookService(PaymentProviderRegistry providerRegistry,
            InboxEventDeduplicationService inboxDeduplicationService,
            PaymentRepository paymentRepository, OrderRepository orderRepository,
            AuditService auditService, CustomerPaymentMethodRegistrar paymentMethodRegistrar) {
        this(providerRegistry, inboxDeduplicationService, paymentRepository,
                orderRepository, auditService, paymentMethodRegistrar, Clock.systemUTC());
    }

    public DefaultPaymentWebhookService(PaymentProviderRegistry providerRegistry,
            InboxEventDeduplicationService inboxDeduplicationService,
            PaymentRepository paymentRepository, OrderRepository orderRepository,
            AuditService auditService) {
        this(providerRegistry, inboxDeduplicationService, paymentRepository,
                orderRepository, auditService, CustomerPaymentMethodRegistrar.NONE,
                Clock.systemUTC());
    }

    DefaultPaymentWebhookService(PaymentProviderRegistry providerRegistry,
            InboxEventDeduplicationService inboxDeduplicationService,
            PaymentRepository paymentRepository, OrderRepository orderRepository,
            AuditService auditService, Clock clock) {
        this(providerRegistry, inboxDeduplicationService, paymentRepository,
                orderRepository, auditService, CustomerPaymentMethodRegistrar.NONE, clock);
    }

    DefaultPaymentWebhookService(PaymentProviderRegistry providerRegistry,
            InboxEventDeduplicationService inboxDeduplicationService,
            PaymentRepository paymentRepository, OrderRepository orderRepository,
            AuditService auditService, CustomerPaymentMethodRegistrar paymentMethodRegistrar,
            Clock clock) {
        this.providerRegistry = Objects.requireNonNull(providerRegistry);
        this.inboxDeduplicationService = Objects.requireNonNull(inboxDeduplicationService);
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.auditService = Objects.requireNonNull(auditService);
        this.paymentMethodRegistrar = Objects.requireNonNull(paymentMethodRegistrar);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    @Transactional
    public PaymentWebhookResult handlePaymentWebhook(
            String providerCode, ProviderWebhookRequest request) {
        Objects.requireNonNull(request, "request is required");
        PaymentProvider provider = providerRegistry.require(providerCode);
        VerifiedProviderWebhook webhook = Objects.requireNonNull(
                provider.verifyAndParseWebhook(request),
                "verified provider webhook is required");
        String normalizedProvider = provider.providerCode().trim().toUpperCase(Locale.ROOT);
        InboxDeduplicationResult inbox = inboxDeduplicationService.claim(
                normalizedProvider, webhook.providerEventId(), sha256(request.body()), clock.instant());
        Payment payment = paymentRepository
                .findByProviderAndProviderPaymentIdAndDeletedAtIsNull(
                        normalizedProvider, webhook.providerPaymentId())
                .orElseThrow(DefaultPaymentWebhookService::unavailable);
        if (inbox.duplicate()) {
            return new PaymentWebhookResult(
                    inbox.inboxEventId(), payment.getId(), payment.getStatus(), true);
        }

        ProviderPaymentVerification verification = Objects.requireNonNull(
                provider.verifyPayment(webhook.providerPaymentId()),
                "provider payment verification is required");
        try {
            AuthoritativePaymentStatusVerifier.fromTrustedWebhook(
                    payment, webhook, verification);
        } catch (IllegalStateException exception) {
            throw new IllegalStateException(
                    "provider payment webhook verification is inconsistent", exception);
        }
        Order verifiedOrder = null;
        if (verification.status() == PaymentStatus.CAPTURED
                && verification.providerPaymentMethodId() != null) {
            verifiedOrder = ownedOrder(payment);
            paymentMethodRegistrar.registerVerified(payment, verifiedOrder, verification, null);
        }
        PaymentStatus previous = payment.getStatus();
        if (previous == verification.status()) {
            return new PaymentWebhookResult(
                    inbox.inboxEventId(), payment.getId(), previous, false);
        }
        applyVerifiedStatus(payment, verification.status());
        payment.markUpdated(null);
        paymentRepository.save(payment);
        Order order = verifiedOrder != null ? verifiedOrder : ownedOrder(payment);
        auditService.recordPaymentStatusChanged(payment.getIkalCompanyId(),
                order.getLegalEntityId(), order.getBrandId(), null, order.getId(), payment.getId(),
                previous.name(), payment.getStatus().name(), "WEBHOOK",
                "Verified provider webhook");
        return new PaymentWebhookResult(
                inbox.inboxEventId(), payment.getId(), payment.getStatus(), false);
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

    private static String sha256(byte[] value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private Order ownedOrder(Payment payment) {
        return orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        payment.getOrderId(), payment.getIkalCompanyId())
                .orElseThrow(DefaultPaymentWebhookService::unavailable);
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("payment");
    }
}
