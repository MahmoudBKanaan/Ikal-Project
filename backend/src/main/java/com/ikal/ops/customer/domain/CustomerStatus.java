package com.ikal.ops.customer.domain;

public enum CustomerStatus {
    PENDING_VERIFICATION,
    ACTIVE,
    INACTIVE,
    BLOCKED;

    public boolean canTransitionTo(CustomerStatus target) {
        if (target == null) {
            return false;
        }
        if (this == target) {
            return true;
        }
        return switch (this) {
            case PENDING_VERIFICATION -> target == ACTIVE || target == INACTIVE || target == BLOCKED;
            case ACTIVE -> target == INACTIVE || target == BLOCKED;
            case INACTIVE -> target == ACTIVE || target == BLOCKED;
            case BLOCKED -> target == INACTIVE;
        };
    }
}
