package com.ikal.ops.payment.domain;

/** Supported server-selected payment rails. No cardholder data is represented here. */
public enum PaymentMethod {
    CASH,
    CARD,
    MADA,
    APPLE_PAY,
    STC_PAY,
    BANK_TRANSFER,
    PLATFORM
}
