package com.ikal.ops.payment.dto;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.Map;
import java.util.UUID;

/** Server-computed aggregate across every payment attempt for one order. */
public record OrderPaymentAggregate(
        UUID orderId,
        int attemptCount,
        Map<PaymentStatus, Long> statusCounts,
        String totalAttemptedAmount,
        String capturedAmount,
        String fullyRefundedAmount,
        String currency,
        UUID latestPaymentId,
        PaymentStatus latestStatus,
        boolean reconciliationRequired) {
    public OrderPaymentAggregate {
        statusCounts = Map.copyOf(statusCounts);
    }
}
