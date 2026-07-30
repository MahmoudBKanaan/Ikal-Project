package com.ikal.ops.order.service;

import java.util.Objects;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Publishes kitchen lifecycle hooks without coupling orders to ticket persistence. */
@Component
public class ApplicationEventOrderKitchenStatusTransitionHook
        implements OrderKitchenStatusTransitionHook {
    private final ApplicationEventPublisher eventPublisher;

    public ApplicationEventOrderKitchenStatusTransitionHook(
            ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher, "eventPublisher is required");
    }

    @Override
    public void onTransition(OrderKitchenStatusTransition transition) {
        eventPublisher.publishEvent(Objects.requireNonNull(transition, "transition is required"));
    }
}
