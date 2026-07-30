package com.ikal.ops.customer.domain;

/** Moderation lifecycle for customer ratings. */
public enum RatingStatus {
    PENDING_MODERATION,
    APPROVED,
    REJECTED,
    HIDDEN;

    public boolean canTransitionTo(RatingStatus target) {
        if (target == null) {
            return false;
        }
        if (this == target) {
            return true;
        }
        return switch (this) {
            case PENDING_MODERATION -> target == APPROVED || target == REJECTED || target == HIDDEN;
            case APPROVED -> target == HIDDEN;
            case REJECTED -> target == PENDING_MODERATION;
            case HIDDEN -> target == APPROVED;
        };
    }
}
