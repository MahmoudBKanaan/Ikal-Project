package com.ikal.ops.legalentity.domain;

public enum LegalEntityStatus {
    ACTIVE,
    SUSPENDED;

    /**
     * LegalEntity lifecycle defined by SKB v3: an active entity may be suspended and a suspended
     * entity may be restored to active. Remaining in the same status is an idempotent update, not
     * a transition.
     */
    public boolean canTransitionTo(LegalEntityStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case ACTIVE -> target == SUSPENDED;
            case SUSPENDED -> target == ACTIVE;
        };
    }
}
