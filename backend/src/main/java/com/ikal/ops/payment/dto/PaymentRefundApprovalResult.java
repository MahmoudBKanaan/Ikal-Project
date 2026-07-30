package com.ikal.ops.payment.dto;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRefundApprovalResult(
        UUID paymentId, String providerRefundId, PaymentStatus status,
        BigDecimal refundedAmount, String currency) { }
