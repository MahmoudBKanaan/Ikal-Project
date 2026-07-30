package com.ikal.ops.payment.dto;

import com.ikal.ops.payment.domain.PaymentStatus;
import java.util.UUID;

public record PaymentWebhookResult(
        UUID inboxEventId, UUID paymentId, PaymentStatus status, boolean duplicate) { }
