package com.ikal.ops.kitchen.domain;

public enum KitchenStatus {
    ACTIVE,
    INACTIVE;

    /** Same-status writes are idempotent updates and are not lifecycle transitions. */
    public boolean canTransitionTo(KitchenStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case ACTIVE -> target == INACTIVE;
            case INACTIVE -> target == ACTIVE;
        };
    }
}
