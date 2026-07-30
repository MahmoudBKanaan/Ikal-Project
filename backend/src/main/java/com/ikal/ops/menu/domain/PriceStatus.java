package com.ikal.ops.menu.domain;

public enum PriceStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(PriceStatus target) {
        return target != null && target != this;
    }
}
