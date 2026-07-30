package com.ikal.ops.product.domain;

public enum ProductVariantStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(ProductVariantStatus target) {
        return target != null && this != target;
    }
}
