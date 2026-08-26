package com.ikal.ops.customer.domain;

/** Closed taxonomy for scoped customer restriction cases. Never a free-form boolean. */
public enum BlacklistReasonCode {
    FRAUD,
    ABUSE,
    PAYMENT,
    POLICY,
    OTHER
}
