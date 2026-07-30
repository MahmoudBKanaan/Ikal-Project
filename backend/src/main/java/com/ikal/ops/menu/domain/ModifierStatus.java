package com.ikal.ops.menu.domain;

public enum ModifierStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(ModifierStatus target) {
        return target != null && target != this;
    }
}
