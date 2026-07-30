package com.ikal.ops.product.domain;

public enum ProductCategoryStatus {
    ACTIVE,
    INACTIVE;

    public boolean canTransitionTo(ProductCategoryStatus target) {
        return target != null && this != target;
    }
}
