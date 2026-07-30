package com.ikal.ops.payment.domain;

/** Payment lifecycle states defined by SKB section 21.1. */
public enum PaymentStatus {
    INITIATED,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    CANCELLED,
    REFUNDED,
    PARTIALLY_REFUNDED
}
