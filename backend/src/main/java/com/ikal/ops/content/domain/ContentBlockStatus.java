package com.ikal.ops.content.domain;

public enum ContentBlockStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(ContentBlockStatus target) {
        return target != null && target != this;
    }
}
