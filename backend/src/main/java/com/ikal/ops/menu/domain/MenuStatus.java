package com.ikal.ops.menu.domain;

public enum MenuStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(MenuStatus target) {
        return target != null && this != target;
    }
}
