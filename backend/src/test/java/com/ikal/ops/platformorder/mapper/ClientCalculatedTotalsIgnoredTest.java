package com.ikal.ops.platformorder.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.order.service.DefaultOrderGrandTotalCalculator;
import com.ikal.ops.order.service.OrderGrandTotalCalculator;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ClientCalculatedTotalsIgnoredTest {
    private static final Set<String> CLIENT_TOTAL_FIELDS = Set.of(
            "subtotal", "discountTotal", "deliveryFee", "taxTotal", "grandTotal",
            "lineTotal", "itemTotal", "orderTotal", "payableTotal", "vatTotal", "total");

    @Test
    void arbitraryClientTotalsDoNotChangeInternalOrderCommand() {
        UUID brandId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        CreateOrderCommand first = map(channelId, payload(brandId, itemId,
                "0.0000", "0.0000", "0.0000", "0.0000", "0.0000"));
        CreateOrderCommand second = map(channelId, payload(brandId, itemId,
                "999999999999999.9999", "-500.0000", "8888.0000",
                "7777.0000", "123456789.0000"));

        assertThat(second).isEqualTo(first);
        assertThat(first.items()).singleElement().satisfies(item -> {
            assertThat(item.menuItemId()).isEqualTo(itemId);
            assertThat(item.quantity()).isEqualTo(2);
        });
    }

    @Test
    void malformedClientTotalsAreIgnoredBecauseTheyAreNeverPricingInputs() {
        UUID brandId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        String payload = """
                {
                  "brandId":"%s",
                  "orderType":"PICKUP",
                  "subtotal":{"forged":true},
                  "discountTotal":[1,2],
                  "deliveryFee":"not-money",
                  "taxTotal":false,
                  "grandTotal":null,
                  "orderTotal":{"amount":1},
                  "payableTotal":"1.00",
                  "items":[{
                    "menuItemId":"%s",
                    "quantity":1,
                    "lineTotal":{"amount":2},
                    "itemTotal":"free",
                    "modifierIds":[],
                    "specificationOptionIds":[]
                  }]
                }
                """.formatted(brandId, itemId);

        CreateOrderCommand command = map(UUID.randomUUID(), payload);

        assertThat(command.brandId()).isEqualTo(brandId);
        assertThat(command.items()).singleElement()
                .extracting(CreateOrderItemCommand::menuItemId)
                .isEqualTo(itemId);
    }

    @Test
    void backendCalculatedGrandTotalIsIndependentOfIgnoredClientTotals() {
        OrderGrandTotalCalculator calculator = new DefaultOrderGrandTotalCalculator();

        BigDecimal authoritative = calculator.calculate(
                new BigDecimal("100.0000"),
                new BigDecimal("20.0000"),
                new BigDecimal("12.0000"),
                new BigDecimal("13.8000"));

        assertThat(authoritative).isEqualByComparingTo("105.8000");
    }

    @Test
    void internalOrderCommandsHaveNoClientTotalComponents() {
        assertThat(componentNames(CreateOrderCommand.class))
                .doesNotContainAnyElementsOf(CLIENT_TOTAL_FIELDS);
        assertThat(componentNames(CreateOrderItemCommand.class))
                .doesNotContainAnyElementsOf(CLIENT_TOTAL_FIELDS);
    }

    private static CreateOrderCommand map(UUID channelId, String payload) {
        return new JsonPlatformPayloadToOrderCommandMapper(new ObjectMapper()).map(
                new ExternalOrderCommand(channelId, null, "EXTERNAL-TOTALS-1", payload));
    }

    private static String payload(UUID brandId, UUID itemId, String subtotal,
            String discountTotal, String deliveryFee, String taxTotal, String grandTotal) {
        return """
                {
                  "brandId":"%s",
                  "orderType":"PICKUP",
                  "subtotal":%s,
                  "discountTotal":%s,
                  "deliveryFee":%s,
                  "taxTotal":%s,
                  "grandTotal":%s,
                  "total":%s,
                  "items":[{
                    "menuItemId":"%s",
                    "quantity":2,
                    "lineTotal":%s,
                    "itemTotal":%s,
                    "modifierIds":[],
                    "specificationOptionIds":[]
                  }]
                }
                """.formatted(brandId, subtotal, discountTotal, deliveryFee, taxTotal,
                grandTotal, grandTotal, itemId, grandTotal, grandTotal);
    }

    private static Set<String> componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(RecordComponent::getName)
                .collect(Collectors.toSet());
    }
}
