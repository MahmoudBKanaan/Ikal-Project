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
class OrderOptionalKitchenTest {
    @Test
    void orderCanExistBeforeKitchenRouting() {
        Order order = order(null);

        assertThat(order.getKitchenId()).isNull();
        assertThat(order.belongsToKitchen(UUID.randomUUID())).isFalse();
        assertThat(order.belongsToKitchen(null)).isFalse();
    }

    @Test
    void kitchenCanBeAssignedDuringDraftPlacedOrAcceptedRouting() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        Order order = order(null);
        order.assignKitchen(first);
        order.place(Instant.now());
        order.assignKitchen(second);
        order.accept();
        order.assignKitchen(first);

        assertThat(order.getKitchenId()).isEqualTo(first);
        assertThat(order.belongsToKitchen(first)).isTrue();
        order.sendToKitchen();
        assertThatThrownBy(() -> order.assignKitchen(second))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("kitchen cannot be assigned from SENT_TO_KITCHEN");
    }

    @Test
    void sendingToKitchenAllowsPerItemKitchenRoutingWithoutAggregateKitchen() {
        Order order = order(null);
        order.place(Instant.now());
        order.accept();

        assertThatNullPointerException().isThrownBy(() -> order.assignKitchen(null))
                .withMessage("kitchenId is required");
        order.sendToKitchen();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.SENT_TO_KITCHEN);
        assertThat(order.getKitchenId()).isNull();
    }

    @Test
    void kitchenMappingAndDatabaseForeignKeyRemainOptional() throws Exception {
        Column column = Order.class.getDeclaredField("kitchenId").getAnnotation(Column.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("kitchen_id");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isTrue();
        assertThat(migration)
                .contains("kitchen_id UUID REFERENCES kitchens(id)")
                .doesNotContain("kitchen_id UUID NOT NULL");
    }

    private static Order order(UUID kitchenId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, kitchenId, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
