package com.ikal.ops.payment.dto;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.UUID;

public record ManagementPaymentRefundResult(
        UUID paymentId,
        String providerRefundId,
        PaymentStatus status,
        String refundedAmount,
        String currency) { }
