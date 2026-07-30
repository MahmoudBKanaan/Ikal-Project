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
class OrderRequiredBrandTest {
    @Test
    void rejectsOrderWithoutBrandIdentity() {
        assertThatNullPointerException().isThrownBy(() -> order(null))
                .withMessage("brandId is required");
    }

    @Test
    void storesRequiredBrandAndSupportsExactBrandScopeCheck() {
        UUID brandId = UUID.randomUUID();
        Order order = order(brandId);

        assertThat(order.getBrandId()).isEqualTo(brandId);
        assertThat(order.belongsToBrand(brandId)).isTrue();
        assertThat(order.belongsToBrand(UUID.randomUUID())).isFalse();
        assertThat(order.belongsToBrand(null)).isFalse();
    }

    @Test
    void brandMappingIsRequiredAndImmutable() throws Exception {
        Column column = Order.class.getDeclaredField("brandId").getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("brand_id");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
    }

    @Test
    void databaseRequiresExistingBrandForeignKey() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("brand_id UUID NOT NULL REFERENCES brands(id)");
    }

    private static Order order(UUID brandId) {
        return new Order(UUID.randomUUID(), null, brandId, null, null, null, UUID.randomUUID(),
                OrderType.PICKUP, new BigDecimal("10.00"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
