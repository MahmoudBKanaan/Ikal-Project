package com.ikal.ops.order.domain;

public enum OrderStatus {
    DRAFT,
    PLACED,
    ACCEPTED,
    SENT_TO_KITCHEN,
    PREPARING,
    READY,
    OUT_FOR_DELIVERY,
    COMPLETED,
    CANCELLED,
    REFUND_REQUESTED,
    REFUNDED
}
