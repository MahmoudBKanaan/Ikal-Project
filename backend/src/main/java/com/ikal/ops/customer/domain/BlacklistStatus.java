package com.ikal.ops.customer.domain;

/** Lifecycle of a scoped customer restriction case. */
public enum BlacklistStatus {
    DRAFT,
    ACTIVE,
    EXPIRED,
    LIFTED;

    public boolean canTransitionTo(BlacklistStatus target) {
        return switch (this) {
            case DRAFT -> target == ACTIVE;
            case ACTIVE -> target == EXPIRED || target == LIFTED;
            case EXPIRED -> target == LIFTED;
            case LIFTED -> false;
        };
    }

    public boolean mayRestrictOrdering() {
        return this == ACTIVE;
    }
}
