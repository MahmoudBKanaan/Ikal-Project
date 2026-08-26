package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OfferDiscountCalculatorTest {
    private final UUID wrap = UUID.randomUUID();
    private final UUID drink = UUID.randomUUID();

    @Test
    void percentagesApplyOnlyToEligibleLines() {
        assertThat(OfferDiscountCalculator.calculate("PERCENTAGE", money("10"), List.of(wrap),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("5.0000");
        assertThat(OfferDiscountCalculator.calculate("PERCENTAGE", money("10"), List.of(),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("7.0000");
        assertThat(OfferDiscountCalculator.calculate("PERCENTAGE", money("10"), List.of(wrap, drink),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("7.0000");
    }

    @Test
    void fixedAmountsHonorItemScopeAndNeverExceedEligibleSubtotal() {
        assertThat(OfferDiscountCalculator.calculate("FIXED_AMOUNT", money("10"), List.of(),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("10.0000");
        assertThat(OfferDiscountCalculator.calculate("FIXED_AMOUNT", money("10"), List.of(wrap),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("10.0000");
        assertThat(OfferDiscountCalculator.calculate("FIXED_AMOUNT", money("40"), List.of(wrap),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("40.0000");
        assertThat(OfferDiscountCalculator.calculate("FIXED_AMOUNT", money("10"), List.of(drink),
                List.of(new CreateOrderItemCommand(wrap, 2, List.of(), List.of())),
                List.of(new ServerPricedOrderItem(money("25"), List.of(), List.of(), 2)),
                money("50")))
                .isEqualByComparingTo("0.0000");
    }

    @Test
    void fixedItemPriceUsesThePublishedOfferUnitPriceOnMatchingLines() {
        assertThat(OfferDiscountCalculator.calculate("FIXED_ITEM_PRICE", money("21"), List.of(wrap),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("8.0000");
        assertThat(OfferDiscountCalculator.calculate("FIXED_ITEM_PRICE", money("21"), List.of(drink),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("0.0000");
        assertThat(OfferDiscountCalculator.calculate("FIXED_ITEM_PRICE", money("21"), List.of(),
                commands(), priced(), money("70")))
                .isEqualByComparingTo("0.0000");
    }

    @Test
    void rejectsUnknownDiscountTypes() {
        assertThatThrownBy(() -> OfferDiscountCalculator.calculate("BOGO", money("1"), List.of(),
                commands(), priced(), money("70")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Unsupported offer discount type");
    }

    private List<CreateOrderItemCommand> commands() {
        return List.of(
                new CreateOrderItemCommand(wrap, 2, List.of(), List.of()),
                new CreateOrderItemCommand(drink, 1, List.of(), List.of()));
    }

    private List<ServerPricedOrderItem> priced() {
        return List.of(
                new ServerPricedOrderItem(money("25"), List.of(), List.of(), 2),
                new ServerPricedOrderItem(money("20"), List.of(), List.of(), 1));
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
