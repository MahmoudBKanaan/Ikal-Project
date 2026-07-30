package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderItemModifierPriceDeltaSnapshotTest {
    @Test
    void capturesTheExactModifierPriceDeltaAtOrderTime() {
        OrderItemModifier snapshot = modifier(new BigDecimal("2.3456"));

        assertThat(snapshot.getPriceDeltaSnapshot()).isEqualByComparingTo("2.3456");
        assertThat(snapshot.getPriceDeltaSnapshot().scale()).isEqualTo(4);
    }

    @Test
    void permitsAZeroPriceDeltaForFreeModifierSelections() {
        OrderItemModifier snapshot = modifier(new BigDecimal("0.0000"));

        assertThat(snapshot.getPriceDeltaSnapshot()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionPriceDeltas() {
        assertInvalidPrice(null);
        assertInvalidPrice(new BigDecimal("-0.0001"));
        assertInvalidPrice(new BigDecimal("1.00001"));
        assertInvalidPrice(new BigDecimal("1234567890123456.1234"));
    }

    @Test
    void priceDeltaSnapshotRemainsImmutableAfterEntityAuditUpdates() {
        OrderItemModifier snapshot = modifier(new BigDecimal("4.5000"));

        snapshot.markUpdated(UUID.randomUUID());

        assertThat(snapshot.getPriceDeltaSnapshot()).isEqualByComparingTo("4.5000");
        assertThat(Arrays.stream(OrderItemModifier.class.getMethods())
                .map(method -> method.getName()))
                .doesNotContain("setPriceDeltaSnapshot", "changePriceDeltaSnapshot", "reprice");
    }

    @Test
    void retainsSnapshotIndependentlyFromLaterModifierCatalogPricing() {
        BigDecimal catalogPriceAtOrderTime = new BigDecimal("3.7500");
        OrderItemModifier snapshot = modifier(catalogPriceAtOrderTime);
        catalogPriceAtOrderTime = new BigDecimal("5.0000");

        assertThat(catalogPriceAtOrderTime).isEqualByComparingTo("5.0000");
        assertThat(snapshot.getPriceDeltaSnapshot()).isEqualByComparingTo("3.7500");
    }

    @Test
    void mapsPriceDeltaAsRequiredImmutableNumericSnapshotAndDatabaseCheck() throws Exception {
        Column column = OrderItemModifier.class.getDeclaredField("priceDeltaSnapshot")
                .getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V117__create_order_item_modifiers.sql"),
                StandardCharsets.UTF_8);

        assertThat(OrderItemModifier.class.getDeclaredField("priceDeltaSnapshot").getType())
                .isEqualTo(BigDecimal.class);
        assertThat(column.name()).isEqualTo("price_delta_snapshot");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("price_delta_snapshot NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("price_delta_snapshot>=0");
    }

    private static void assertInvalidPrice(BigDecimal priceDelta) {
        assertThatThrownBy(() -> modifier(priceDelta))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("priceDeltaSnapshot is invalid");
    }

    private static OrderItemModifier modifier(BigDecimal priceDelta) {
        return new OrderItemModifier(UUID.randomUUID(), UUID.randomUUID(), "Extra Cheese",
                "جبنة إضافية", priceDelta);
    }
}
