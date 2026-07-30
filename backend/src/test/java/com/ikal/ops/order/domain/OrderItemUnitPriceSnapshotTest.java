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
class OrderItemUnitPriceSnapshotTest {
    @Test
    void capturesTheExactUnitPriceAndDerivesTotalFromQuantity() {
        OrderItem item = item(3, new BigDecimal("12.3456"));

        assertThat(item.getUnitPrice()).isEqualByComparingTo("12.3456");
        assertThat(item.getUnitPrice().scale()).isEqualTo(4);
        assertThat(item.getTotalPrice()).isEqualByComparingTo("37.0368");
    }

    @Test
    void permitsAZeroUnitPriceSnapshotForComplimentaryItems() {
        OrderItem item = item(2, new BigDecimal("0.0000"));

        assertThat(item.getUnitPrice()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(item.getTotalPrice()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionUnitPrices() {
        assertInvalidUnitPrice(null, "unitPrice is invalid");
        assertInvalidUnitPrice(new BigDecimal("-0.0001"), "unitPrice is invalid");
        assertInvalidUnitPrice(new BigDecimal("1.00001"), "unitPrice is invalid");
        assertInvalidUnitPrice(new BigDecimal("1234567890123456.1234"),
                "unitPrice is invalid");
    }

    @Test
    void rejectsQuantityMultiplicationThatWouldOverflowMoneyPrecision() {
        assertThatThrownBy(() -> item(999, new BigDecimal("999999999999999.9999")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("totalPrice is invalid");
    }

    @Test
    void retainsUnitPriceSnapshotAcrossLifecycleAndExposesNoMutationMethod() {
        OrderItem item = item(2, new BigDecimal("25.0000"));

        item.confirm();
        item.markPreparing();
        item.markReady();
        item.complete();

        assertThat(item.getUnitPrice()).isEqualByComparingTo("25.0000");
        assertThat(item.getTotalPrice()).isEqualByComparingTo("50.0000");
        assertThat(Arrays.stream(OrderItem.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setUnitPrice", "changeUnitPrice", "reprice");
    }

    @Test
    void mapsUnitPriceAsRequiredImmutableNumericSnapshotAndDatabaseChecks() throws Exception {
        Column column = OrderItem.class.getDeclaredField("unitPrice").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V116__create_order_items.sql"),
                StandardCharsets.UTF_8);

        assertThat(OrderItem.class.getDeclaredField("unitPrice").getType())
                .isEqualTo(BigDecimal.class);
        assertThat(column.name()).isEqualTo("unit_price");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("unit_price NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("unit_price>=0");
        assertThat(migration).contains("total_price=unit_price*quantity");
    }

    private static void assertInvalidUnitPrice(BigDecimal unitPrice, String message) {
        assertThatThrownBy(() -> item(1, unitPrice))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static OrderItem item(int quantity, BigDecimal unitPrice) {
        return new OrderItem(UUID.randomUUID(), UUID.randomUUID(), null,
                "Chicken Burger", "برجر دجاج", quantity, unitPrice);
    }
}
