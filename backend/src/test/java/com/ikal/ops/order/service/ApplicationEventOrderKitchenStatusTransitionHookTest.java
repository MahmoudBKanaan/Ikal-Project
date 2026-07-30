package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.verify;

import com.ikal.ops.order.domain.OrderStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

@Tag("unit")
class ApplicationEventOrderKitchenStatusTransitionHookTest {

    @Test
    void publishesTransitionForTransactionalKitchenConsumers() {
        ApplicationEventPublisher publisher = org.mockito.Mockito.mock(
                ApplicationEventPublisher.class);
        ApplicationEventOrderKitchenStatusTransitionHook hook =
                new ApplicationEventOrderKitchenStatusTransitionHook(publisher);
        OrderKitchenStatusTransition transition = new OrderKitchenStatusTransition(
                UUID.randomUUID(), UUID.randomUUID(), OrderStatus.SENT_TO_KITCHEN,
                OrderStatus.PREPARING, UUID.randomUUID(), Instant.parse("2026-07-14T12:00:00Z"));

        hook.onTransition(transition);

        verify(publisher).publishEvent(transition);
    }

    @Test
    void rejectsMissingPublisherAndTransition() {
        assertThatNullPointerException()
                .isThrownBy(() -> new ApplicationEventOrderKitchenStatusTransitionHook(null))
                .withMessage("eventPublisher is required");
        ApplicationEventPublisher publisher = org.mockito.Mockito.mock(
                ApplicationEventPublisher.class);
        ApplicationEventOrderKitchenStatusTransitionHook hook =
                new ApplicationEventOrderKitchenStatusTransitionHook(publisher);
        assertThatNullPointerException()
                .isThrownBy(() -> hook.onTransition(null))
                .withMessage("transition is required");
    }
}
