package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderPlacedAtTest {
    @Test
    void remainsNullUntilTheOrderIsPlaced() {
        Order order = order();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void recordsTheServerSuppliedPlacementInstantExactly() {
        Order order = order();
        Instant placedAt = Instant.parse("2026-07-14T12:34:56.789Z");

        order.place(placedAt);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(order.getPlacedAt()).isEqualTo(placedAt);
    }

    @Test
    void requiresAPlacementInstantAndDoesNotPartiallyTransition() {
        Order order = order();

        assertThatNullPointerException().isThrownBy(() -> order.place(null))
                .withMessage("placedAt is required");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void placementInstantCannotBeReassignedAfterPlacement() {
        Order order = order();
        Instant original = Instant.parse("2026-07-14T12:00:00Z");
        order.place(original);

        assertThatThrownBy(() -> order.place(Instant.parse("2026-07-14T13:00:00Z")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was PLACED");
        assertThat(order.getPlacedAt()).isEqualTo(original);
    }

    @Test
    void mapsPlacedAtAsAnInstantAndEnforcesTheDatabaseLifecycleInvariant() throws Exception {
        Column column = Order.class.getDeclaredField("placedAt").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("placedAt").getType()).isEqualTo(Instant.class);
        assertThat(column.name()).isEqualTo("placed_at");
        assertThat(column.nullable()).isTrue();
        assertThat(migration).contains("placed_at TIMESTAMPTZ");
        assertThat(migration).contains(
                "CONSTRAINT ck_orders_placed_at CHECK((status='DRAFT' AND placed_at IS NULL) "
                        + "OR (status<>'DRAFT' AND placed_at IS NOT NULL) OR status='CANCELLED')");
    }

    private static Order order() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1.5000"),
                new BigDecimal("11.5000"), "SAR", null);
    }
}
