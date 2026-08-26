package com.ikal.ops.customer.domain;

/** Lifecycle of a customer privacy request. */
public enum PrivacyRequestStatus {
    SUBMITTED,
    IN_REVIEW,
    RESOLVED,
    REJECTED;

    public boolean isOpen() {
        return this == SUBMITTED || this == IN_REVIEW;
    }

    public boolean canTransitionTo(PrivacyRequestStatus target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case SUBMITTED -> target == IN_REVIEW || target == RESOLVED || target == REJECTED;
            case IN_REVIEW -> target == RESOLVED || target == REJECTED;
            case RESOLVED, REJECTED -> false;
        };
    }
}
