package com.ikal.ops.order.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.order.domain.OrderStatus;
import java.time.Instant;
import java.util.UUID;

public record OrderTransitionResult(
        UUID orderId,
        OrderStatus status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant changedAt) {
}
