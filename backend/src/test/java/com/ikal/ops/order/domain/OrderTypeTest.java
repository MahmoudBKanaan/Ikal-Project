package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderTypeTest {
    @Test
    void definesExactlyTheSkbOrderTypes() {
        assertThat(OrderType.values()).containsExactly(
                OrderType.PICKUP,
                OrderType.DELIVERY,
                OrderType.DINE_IN,
                OrderType.DRIVE_THROUGH,
                OrderType.PLATFORM_DELIVERY);
    }

    @Test
    void orderTypeIsRequiredAndRetained() {
        assertThatNullPointerException().isThrownBy(() -> order(null))
                .withMessage("orderType is required");
        for (OrderType type : OrderType.values()) {
            assertThat(order(type).getOrderType()).isEqualTo(type);
        }
    }

    @Test
    void onlyDeliveryTypesCanEnterOutForDeliveryState() {
        for (OrderType type : new OrderType[]{OrderType.DELIVERY, OrderType.PLATFORM_DELIVERY}) {
            Order order = ready(type);
            order.markOutForDelivery();
            assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        }
        for (OrderType type : new OrderType[]{OrderType.PICKUP, OrderType.DINE_IN,
                OrderType.DRIVE_THROUGH}) {
            Order order = ready(type);
            assertThatThrownBy(order::markOutForDelivery)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("order type does not support delivery dispatch");
            order.complete();
            assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        }
    }

    @Test
    void mapsOrderTypeAsImmutableStringAndConstrainsDatabaseValues() throws Exception {
        Column column = Order.class.getDeclaredField("orderType").getAnnotation(Column.class);
        Enumerated enumerated = Order.class.getDeclaredField("orderType")
                .getAnnotation(Enumerated.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("order_type");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
        assertThat(migration).contains(
                "order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH','PLATFORM_DELIVERY')");
    }

    private static Order ready(OrderType type) {
        Order order = order(type);
        order.place(Instant.now());
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }

    private static Order order(OrderType type) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, UUID.randomUUID(), null,
                UUID.randomUUID(), type, new BigDecimal("10.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
