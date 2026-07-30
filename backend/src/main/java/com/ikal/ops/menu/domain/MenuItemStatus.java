package com.ikal.ops.menu.domain;

public enum MenuItemStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(MenuItemStatus target) {
        return target != null && this != target;
    }
}
