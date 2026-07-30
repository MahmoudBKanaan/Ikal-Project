package com.ikal.ops.brand.domain;

public enum BrandStatus {
    ACTIVE,
    INACTIVE;

    /** Same-status writes are idempotent updates and are not lifecycle transitions. */
    public boolean canTransitionTo(BrandStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case ACTIVE -> target == INACTIVE;
            case INACTIVE -> target == ACTIVE;
        };
    }
}
