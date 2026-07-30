package com.ikal.ops.payment.dto;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.UUID;

public record PaymentVerificationResult(UUID paymentId, PaymentStatus status) { }
