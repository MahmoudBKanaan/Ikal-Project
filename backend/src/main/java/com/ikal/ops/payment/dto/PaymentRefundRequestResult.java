package com.ikal.ops.payment.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRefundRequestResult(
        UUID paymentId, UUID orderId, BigDecimal amount, String currency,
        String status) { }
