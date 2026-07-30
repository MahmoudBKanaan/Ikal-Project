package com.ikal.ops.order.service;

/** Extension point for the minimal kitchen board and future kitchen production module. */
@FunctionalInterface
public interface OrderKitchenStatusTransitionHook {
    void onTransition(OrderKitchenStatusTransition transition);
}
