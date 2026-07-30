package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.money.CurrencyCodes;
import com.ikal.ops.common.money.MoneyConstants;
import com.ikal.ops.order.dto.CustomerOrderSummary;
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
class OrderCurrencyTest {
    @Test
    void usesAndRetainsTheSkbDefaultSarCurrency() {
        assertThat(MoneyConstants.DEFAULT_CURRENCY).isEqualTo(CurrencyCodes.SAR);
        assertThat(order("SAR").getCurrency()).isEqualTo("SAR");
    }

    @Test
    void normalizesValidIsoCurrencyCodes() {
        assertThat(order(" sar ").getCurrency()).isEqualTo("SAR");
        assertThat(order("usd").getCurrency()).isEqualTo("USD");
    }

    @Test
    void rejectsMissingBlankMalformedAndUnknownCurrencies() {
        assertThatThrownBy(() -> order(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("currency is required");
        for (String currency : new String[]{"", "  ", "SA", "S4R", "ZZZ"}) {
            assertThatThrownBy(() -> order(currency))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("currency is invalid");
        }
    }

    @Test
    void currencyCannotBeChangedAfterOrderCreation() {
        Order order = order("SAR");

        assertThat(Arrays.stream(Order.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setCurrency", "changeCurrency");
        assertThat(order.getCurrency()).isEqualTo("SAR");
    }

    @Test
    void mapsAndProjectsCurrencyAsARequiredImmutableThreeLetterCode() throws Exception {
        Column column = Order.class.getDeclaredField("currency").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("currency").getType()).isEqualTo(String.class);
        assertThat(CustomerOrderSummary.class.getRecordComponents())
                .anySatisfy(component -> {
                    assertThat(component.getName()).isEqualTo("currency");
                    assertThat(component.getType()).isEqualTo(String.class);
                });
        assertThat(column.name()).isEqualTo("currency");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(3);
        assertThat(migration).contains("currency VARCHAR(3) NOT NULL");
        assertThat(migration).contains("currency ~ '^[A-Z]{3}$'");
    }

    private static Order order(String currency) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("100.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("15.0000"),
                new BigDecimal("115.0000"), currency, null);
    }
}
