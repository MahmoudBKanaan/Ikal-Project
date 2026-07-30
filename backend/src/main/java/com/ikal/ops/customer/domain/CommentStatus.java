package com.ikal.ops.customer.domain;

/** Moderation lifecycle for customer comments. */
public enum CommentStatus {
    PENDING_MODERATION,
    APPROVED,
    REJECTED,
    HIDDEN;

    public boolean canTransitionTo(CommentStatus target) {
        if (target == null) return false;
        if (this == target) return true;
        return switch (this) {
            case PENDING_MODERATION -> target == APPROVED || target == REJECTED || target == HIDDEN;
            case APPROVED -> target == HIDDEN;
            case REJECTED -> target == PENDING_MODERATION;
            case HIDDEN -> target == APPROVED;
        };
    }
}
