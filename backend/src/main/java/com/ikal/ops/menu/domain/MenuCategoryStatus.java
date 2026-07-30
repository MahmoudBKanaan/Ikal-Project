package com.ikal.ops.menu.domain;

public enum MenuCategoryStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(MenuCategoryStatus target) {
        return target != null && this != target;
    }
}
