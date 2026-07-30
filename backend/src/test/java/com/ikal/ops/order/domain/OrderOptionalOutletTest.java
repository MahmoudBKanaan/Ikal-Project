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
class OrderOptionalOutletTest {
    @Test
    void orderCanExistWithoutOutletRouting() {
        Order order = order(null);

        assertThat(order.getOutletId()).isNull();
        assertThat(order.belongsToOutlet(UUID.randomUUID())).isFalse();
        assertThat(order.belongsToOutlet(null)).isFalse();
    }

    @Test
    void orderCanOptionallyReferenceOneOutletAndCheckScope() {
        UUID outletId = UUID.randomUUID();
        Order order = order(outletId);

        assertThat(order.getOutletId()).isEqualTo(outletId);
        assertThat(order.belongsToOutlet(outletId)).isTrue();
        assertThat(order.belongsToOutlet(UUID.randomUUID())).isFalse();
    }

    @Test
    void outletMappingIsNullableAndImmutableAfterCreation() throws Exception {
        Column column = Order.class.getDeclaredField("outletId").getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("outlet_id");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void databaseKeepsOutletForeignKeyOptional() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration)
                .contains("outlet_id UUID REFERENCES outlets(id)")
                .doesNotContain("outlet_id UUID NOT NULL");
    }

    private static Order order(UUID outletId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), outletId, null, null,
                UUID.randomUUID(), OrderType.PLATFORM_DELIVERY, new BigDecimal("10.00"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("1.50"),
                new BigDecimal("11.50"), "SAR", null);
    }
}
