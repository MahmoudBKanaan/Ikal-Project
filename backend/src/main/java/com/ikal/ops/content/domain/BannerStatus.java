package com.ikal.ops.content.domain;

public enum BannerStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(BannerStatus target) {
        return target != null && target != this;
    }
}
