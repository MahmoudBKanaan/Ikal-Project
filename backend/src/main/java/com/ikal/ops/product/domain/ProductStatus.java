package com.ikal.ops.product.domain;

public enum ProductStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(ProductStatus target) {
        return target != null && this != target;
    }
}
