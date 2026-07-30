package com.ikal.ops.menu.domain;

public enum ModifierGroupStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(ModifierGroupStatus target) {
        return target != null && target != this;
    }
}
