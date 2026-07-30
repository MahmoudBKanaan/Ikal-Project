package com.ikal.ops.payment.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.repository.OrderRepository;
import com.ikal.ops.order.service.OrderRefundRequestService;
import com.ikal.ops.payment.command.RequestPaymentRefundCommand;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentStatus;
import com.ikal.ops.payment.dto.PaymentRefundRequestResult;
import com.ikal.ops.payment.repository.PaymentRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPaymentRefundRequestService implements PaymentRefundRequestService {
    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final OrderRefundRequestService orderRefundRequestService;
    private final AuditService auditService;

    public DefaultPaymentRefundRequestService(PaymentRepository paymentRepository,
            OrderRepository orderRepository,
            OrderRefundRequestService orderRefundRequestService,
            AuditService auditService) {
        this.paymentRepository = Objects.requireNonNull(paymentRepository);
        this.orderRepository = Objects.requireNonNull(orderRepository);
        this.orderRefundRequestService = Objects.requireNonNull(orderRefundRequestService);
        this.auditService = Objects.requireNonNull(auditService);
    }

    @Override
    @Transactional
    public PaymentRefundRequestResult requestRefund(
            RequestPaymentRefundCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Objects.requireNonNull(user, "user is required");
        Payment payment = paymentRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        command.paymentId(), user.ikalCompanyId())
                .orElseThrow(DefaultPaymentRefundRequestService::unavailable);
        if (payment.getStatus() != PaymentStatus.CAPTURED) {
            throw new IllegalStateException("refund requires a CAPTURED payment");
        }
        if (command.amount().compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("refund amount exceeds captured payment amount");
        }
        Order order = orderRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        payment.getOrderId(), user.ikalCompanyId())
                .orElseThrow(DefaultPaymentRefundRequestService::unavailable);

        orderRefundRequestService.requestRefund(order.getId(), user);
        auditService.recordRefundAction(payment.getIkalCompanyId(),
                order.getLegalEntityId(), order.getBrandId(), user.userId(), order.getId(),
                payment.getId(), "REQUESTED", command.amount(), payment.getCurrency(),
                command.reason());
        return new PaymentRefundRequestResult(payment.getId(), order.getId(),
                command.amount(), payment.getCurrency(), "REQUESTED");
    }

    private static NotFoundOrAccessDeniedException unavailable() {
        return NotFoundOrAccessDeniedException.forResource("payment");
    }
}
