package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.ServerResolvedDeliveryFee;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DefaultOrderDeliveryFeeCalculatorTest {
    private final OrderDeliveryFeeCalculator calculator =
            new DefaultOrderDeliveryFeeCalculator();

    @Test
    void usesBackendResolvedFeeForDeliveryOrder() {
        BigDecimal fee = calculator.calculate(
                OrderType.DELIVERY, fee("15.7500"));

        assertThat(fee).isEqualByComparingTo("15.7500");
        assertThat(fee.scale()).isEqualTo(4);
    }

    @Test
    void supportsBackendResolvedPlatformDeliveryAndFreeDelivery() {
        assertThat(calculator.calculate(OrderType.PLATFORM_DELIVERY, fee("12.0000")))
                .isEqualByComparingTo("12.0000");
        assertThat(calculator.calculate(OrderType.DELIVERY, fee("0.0000")))
                .isEqualByComparingTo("0.0000");
    }

    @Test
    void forcesNonDeliveryOrderTypesToZero() {
        for (OrderType type : new OrderType[]{
                OrderType.PICKUP, OrderType.DINE_IN, OrderType.DRIVE_THROUGH}) {
            assertThat(calculator.calculate(type, null)).isEqualByComparingTo("0.0000");
            assertThat(calculator.calculate(type, fee("0.0000")))
                    .isEqualByComparingTo("0.0000");
        }
    }

    @Test
    void rejectsPositiveDeliveryFeeForNonDeliveryOrder() {
        assertThatThrownBy(() -> calculator.calculate(OrderType.PICKUP, fee("1.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("delivery fee is not allowed for order type");
    }

    @Test
    void rejectsMissingTypeOrMissingDeliveryFee() {
        assertThatThrownBy(() -> calculator.calculate(null, fee("1.0000")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("orderType is required");
        assertThatThrownBy(() -> calculator.calculate(OrderType.DELIVERY, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("resolved delivery fee is required");
    }

    @Test
    void rejectsInvalidBackendResolvedFees() {
        assertThatThrownBy(() -> new ServerResolvedDeliveryFee(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("amount is required");
        assertThatThrownBy(() -> fee("-0.0001"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("money amount must not be negative");
        assertThatThrownBy(() -> fee("1.00001"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
        assertThatThrownBy(() -> fee("1234567890123456.1234"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");
    }

    @Test
    void clientOrderCommandContainsNoAuthoritativeDeliveryFeeField() {
        assertThat(Arrays.stream(CreateOrderCommand.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("deliveryFee", "deliveryFeeAmount");
    }

    private static ServerResolvedDeliveryFee fee(String amount) {
        return new ServerResolvedDeliveryFee(new BigDecimal(amount));
    }
}
