package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderStateTransitionMatrixTest {
    private static final Instant PLACED_AT = Instant.parse("2026-07-14T12:00:00Z");

    @Test
    void cancellationIsAllowedFromEverySkbEarlyLifecycleState() {
        Order draft = order();
        Order placed = order();
        placed.place(PLACED_AT);
        Order accepted = order();
        accepted.place(PLACED_AT);
        accepted.accept();

        List.of(draft, placed, accepted).forEach(Order::cancel);

        assertThat(List.of(draft.getStatus(), placed.getStatus(), accepted.getStatus()))
                .containsOnly(OrderStatus.CANCELLED);
    }

    @Test
    void forwardTransitionsCannotBeSkippedAndFailedCommandsDoNotMutateState() {
        Order draft = order();
        List<Runnable> invalidCommands = List.of(
                draft::accept,
                draft::sendToKitchen,
                draft::markPreparing,
                draft::markReady,
                draft::markOutForDelivery,
                draft::complete,
                draft::requestRefund,
                draft::markRefunded);

        invalidCommands.forEach(command -> {
            assertThatThrownBy(command::run).isInstanceOf(IllegalStateException.class);
            assertThat(draft.getStatus()).isEqualTo(OrderStatus.DRAFT);
        });
    }

    @Test
    void cancelledAndRefundedOrdersRejectEveryFurtherLifecycleCommand() {
        Order cancelled = order();
        cancelled.cancel();

        Order refunded = order();
        refunded.place(PLACED_AT);
        refunded.accept();
        refunded.sendToKitchen();
        refunded.markPreparing();
        refunded.markReady();
        refunded.complete();
        refunded.requestRefund();
        refunded.markRefunded();

        assertTerminal(cancelled, OrderStatus.CANCELLED);
        assertTerminal(refunded, OrderStatus.REFUNDED);
    }

    private static void assertTerminal(Order order, OrderStatus expected) {
        List<Runnable> commands = List.of(
                () -> order.place(PLACED_AT),
                order::accept,
                order::sendToKitchen,
                order::markPreparing,
                order::markReady,
                order::markOutForDelivery,
                order::complete,
                order::cancel,
                order::requestRefund,
                order::markRefunded);

        commands.forEach(command -> {
            assertThatThrownBy(command::run).isInstanceOf(IllegalStateException.class);
            assertThat(order.getStatus()).isEqualTo(expected);
        });
    }

    private static Order order() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null,
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("10.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1.5000"), new BigDecimal("11.5000"), "SAR", null);
    }
}
