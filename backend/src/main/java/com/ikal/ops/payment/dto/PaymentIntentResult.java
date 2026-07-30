package com.ikal.ops.payment.dto;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.net.URI;
import java.util.UUID;

public record PaymentIntentResult(
        UUID paymentId, PaymentStatus status, URI checkoutUrl) { }
