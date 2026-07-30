package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderOptionalCustomerTest {
    @Test
    void orderWithoutCustomerIdentityIsGuestOrder() {
        Order order = order(null);

        assertThat(order.getCustomerId()).isNull();
        assertThat(order.isGuestOrder()).isTrue();
        assertThat(order.belongsToCustomer(UUID.randomUUID())).isFalse();
        assertThat(order.belongsToCustomer(null)).isFalse();
    }

    @Test
    void orderCanOptionallyBelongToAuthenticatedCustomer() {
        UUID customerId = UUID.randomUUID();
        Order order = order(customerId);

        assertThat(order.getCustomerId()).isEqualTo(customerId);
        assertThat(order.isGuestOrder()).isFalse();
        assertThat(order.belongsToCustomer(customerId)).isTrue();
        assertThat(order.belongsToCustomer(UUID.randomUUID())).isFalse();
    }

    @Test
    void customerMappingIsNullableAndImmutableAfterOrderCreation() throws Exception {
        Column column = Order.class.getDeclaredField("customerId").getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("customer_id");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void databaseKeepsCustomerForeignKeyOptional() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration)
                .contains("customer_id UUID REFERENCES customers(id)")
                .doesNotContain("customer_id UUID NOT NULL");
    }

    private static Order order(UUID customerId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, customerId,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
