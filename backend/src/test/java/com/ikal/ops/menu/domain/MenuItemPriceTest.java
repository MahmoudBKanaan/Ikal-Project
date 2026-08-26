package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class MenuItemPriceTest {

    @Test
    void createsNormalizedActiveGlobalPrice() {
        LocalDate today = LocalDate.of(2026, 7, 13);
        MenuItemPrice price = new MenuItemPrice(
                UUID.randomUUID(), null, null, new BigDecimal("25.5"), "sar", true, today, null);

        assertThat(price.getPrice()).isEqualByComparingTo("25.5000");
        assertThat(price.getCurrency()).isEqualTo("SAR");
        assertThat(price.getOutletId()).isNull();
        assertThat(price.getSalesChannelId()).isNull();
        assertThat(price.isTaxIncluded()).isTrue();
        assertThat(price.getStatus()).isEqualTo(PriceStatus.ACTIVE);
        assertThat(price.isEffectiveOn(today.plusYears(1))).isTrue();
    }

    @Test
    void updatesPriceScheduleAndLifecycle() {
        MenuItemPrice price = price();
        LocalDate from = LocalDate.of(2026, 8, 1);
        LocalDate to = LocalDate.of(2026, 8, 31);

        price.changePrice(new BigDecimal("30.0000"), "SAR", false);
        price.reschedule(from, to);

        assertThat(price.getPrice()).isEqualByComparingTo("30.0000");
        assertThat(price.isTaxIncluded()).isFalse();
        assertThat(price.isEffectiveOn(from.minusDays(1))).isFalse();
        assertThat(price.isEffectiveOn(from)).isTrue();
        assertThat(price.isEffectiveOn(to)).isTrue();
        assertThat(price.isEffectiveOn(to.plusDays(1))).isFalse();

        price.deactivate("superseded");
        assertThat(price.isEffectiveOn(from)).isFalse();
        assertThat(price.getStatus()).isEqualTo(PriceStatus.INACTIVE);
    }

    @Test
    void rejectsInvalidMoneyCurrencyAndDateRange() {
        UUID itemId = UUID.randomUUID();
        LocalDate today = LocalDate.of(2026, 7, 13);

        assertThatThrownBy(() -> new MenuItemPrice(
                        itemId, null, null, new BigDecimal("-0.01"), "SAR", true, today, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MenuItemPrice(
                        itemId, null, null, BigDecimal.ONE, "RIYAL", true, today, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MenuItemPrice(
                        itemId, null, null, BigDecimal.ONE, "SAR", true, today, today.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("validTo must not be before validFrom");
    }

    private static MenuItemPrice price() {
        return new MenuItemPrice(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                new BigDecimal("25.0000"),
                "SAR",
                true,
                LocalDate.of(2026, 7, 1),
                null);
    }
}
