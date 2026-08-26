package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.ServerResolvedTaxRule;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DefaultOrderTaxTotalCalculatorTest {
    private final OrderTaxTotalCalculator calculator = new DefaultOrderTaxTotalCalculator();

    @Test
    void appliesSaudiFifteenPercentVatToEveryTaxableOrderTotal() {
        assertThat(calculator.calculate(money("100.0000"), money("0.0000"),
                money("0.0000"), rule("0.150000", true)))
                .isEqualByComparingTo("15.0000");
        assertThat(calculator.calculate(money("100.0000"), money("20.0000"),
                money("12.0000"), rule("0.150000", true)))
                .isEqualByComparingTo("13.8000");
    }

    @Test
    void calculatesTaxAfterDiscountUsingBackendResolvedRate() {
        BigDecimal tax = calculator.calculate(money("100.0000"), money("20.0000"),
                money("12.0000"), rule("0.150000", false));

        assertThat(tax).isEqualByComparingTo("12.0000");
        assertThat(tax.scale()).isEqualTo(4);
    }

    @Test
    void includesDeliveryFeeOnlyWhenBackendTaxRuleRequiresIt() {
        assertThat(calculator.calculate(money("100.0000"), money("20.0000"),
                money("12.0000"), rule("0.150000", true)))
                .isEqualByComparingTo("13.8000");
        assertThat(calculator.calculate(money("100.0000"), money("20.0000"),
                money("12.0000"), rule("0.150000", false)))
                .isEqualByComparingTo("12.0000");
    }

    @Test
    void supportsBackendConfiguredTaxExemption() {
        assertThat(calculator.calculate(money("100.0000"), money("0.0000"),
                money("10.0000"), rule("0", true)))
                .isEqualByComparingTo("0.0000");
    }

    @Test
    void roundsCalculatedTaxToMoneyScaleUsingProjectRoundingRule() {
        assertThat(calculator.calculate(money("0.3333"), money("0.0000"),
                money("0.0000"), rule("0.150000", false)))
                .isEqualByComparingTo("0.0500");
    }

    @Test
    void rejectsDiscountAboveSubtotalAndTaxableBaseOverflow() {
        assertThatThrownBy(() -> calculator.calculate(money("10.0000"), money("10.0001"),
                money("0.0000"), rule("0.15", false)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("discountTotal exceeds subtotal");

        assertThatThrownBy(() -> calculator.calculate(money("999999999999999.9999"),
                money("0.0000"), money("0.0001"), rule("0.15", true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");
    }

    @Test
    void validatesBackendResolvedTaxRule() {
        assertThatThrownBy(() -> new ServerResolvedTaxRule(null, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("tax rate is required");
        assertThatThrownBy(() -> rule("-0.000001", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tax rate must be between 0 and 1");
        assertThatThrownBy(() -> rule("1.000001", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tax rate must be between 0 and 1");
        assertThatThrownBy(() -> rule("0.1234567", false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("tax rate must have at most 6 decimal places");
    }

    @Test
    void rejectsMissingOrInvalidCalculationInputs() {
        assertThatThrownBy(() -> calculator.calculate(null, money("0.0000"),
                money("0.0000"), rule("0.15", false)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("amount is required");
        assertThatThrownBy(() -> calculator.calculate(money("10.0000"), money("0.0000"),
                money("0.0000"), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("tax rule is required");
        assertThatThrownBy(() -> calculator.calculate(money("10.0000"), money("-0.0001"),
                money("0.0000"), rule("0.15", false)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("money amount must not be negative");
    }

    @Test
    void clientOrderCommandContainsNoAuthoritativeTaxFields() {
        assertThat(Arrays.stream(CreateOrderCommand.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("tax", "taxRate", "taxTotal");
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private static ServerResolvedTaxRule rule(String rate, boolean deliveryFeeTaxable) {
        return new ServerResolvedTaxRule(new BigDecimal(rate), deliveryFeeTaxable);
    }
}
