package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderSalesChannelTest {
    @Test
    void rejectsOrderWithoutSalesChannelIdentity() {
        assertThatNullPointerException().isThrownBy(() -> order(null))
                .withMessage("salesChannelId is required");
    }

    @Test
    void retainsRequiredSalesChannelAndSupportsExactChannelCheck() {
        UUID channelId = UUID.randomUUID();
        Order order = order(channelId);

        assertThat(order.getSalesChannelId()).isEqualTo(channelId);
        assertThat(order.belongsToSalesChannel(channelId)).isTrue();
        assertThat(order.belongsToSalesChannel(UUID.randomUUID())).isFalse();
        assertThat(order.belongsToSalesChannel(null)).isFalse();
    }

    @Test
    void salesChannelMappingIsRequiredAndImmutable() throws Exception {
        Column column = Order.class.getDeclaredField("salesChannelId").getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("sales_channel_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void databaseRequiresExistingSalesChannelForeignKeyAndIndex() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration)
                .contains("sales_channel_id UUID NOT NULL REFERENCES sales_channels(id)")
                .contains("CREATE INDEX ix_orders_sales_channel ON orders(sales_channel_id)");
    }

    private static Order order(UUID salesChannelId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                salesChannelId, OrderType.PICKUP, new BigDecimal("10.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
