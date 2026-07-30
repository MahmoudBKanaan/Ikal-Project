package com.ikal.ops.customer.domain;

/** Lifecycle of an SKB v3 customer blacklist record. */
public enum BlacklistStatus {
    ACTIVE,
    LIFTED;

    public boolean canTransitionTo(BlacklistStatus target) {
        return this == ACTIVE && target == LIFTED;
    }
}
