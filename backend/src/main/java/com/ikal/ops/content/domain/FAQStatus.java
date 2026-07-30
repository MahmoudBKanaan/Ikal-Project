package com.ikal.ops.content.domain;

public enum FAQStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(FAQStatus target) {
        return target != null && target != this;
    }
}
