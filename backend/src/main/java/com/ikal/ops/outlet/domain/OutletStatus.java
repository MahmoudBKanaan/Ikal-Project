package com.ikal.ops.outlet.domain;

public enum OutletStatus {
    ACTIVE,
    INACTIVE;

    /** Same-status writes are idempotent updates and are not lifecycle transitions. */
    public boolean canTransitionTo(OutletStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case ACTIVE -> target == INACTIVE;
            case INACTIVE -> target == ACTIVE;
        };
    }
}
