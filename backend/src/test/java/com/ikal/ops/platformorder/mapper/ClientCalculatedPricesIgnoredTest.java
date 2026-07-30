package com.ikal.ops.platformorder.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ClientCalculatedPricesIgnoredTest {
    private static final Set<String> FORBIDDEN_MONEY_FIELDS = Set.of(
            "price", "basePrice", "unitPrice", "lineTotal", "totalPrice",
            "modifierPriceDelta", "specificationPriceDelta", "subtotal",
            "discount", "discountTotal", "deliveryFee", "tax", "taxRate",
            "taxTotal", "grandTotal", "total");

    @Test
    void differentClientCalculatedPricesProduceIdenticalInternalOrderCommand() {
        UUID channelId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID modifierId = UUID.randomUUID();
        UUID optionId = UUID.randomUUID();

        CreateOrderCommand cheap = map(channelId, accountId, payload(
                brandId, outletId, itemId, modifierId, optionId,
                "0.0001", "0.0001", "0.0001", "0.0001"));
        CreateOrderCommand expensive = map(channelId, accountId, payload(
                brandId, outletId, itemId, modifierId, optionId,
                "999999999999999.9999", "500000.0000", "750000.0000", "999999.0000"));

        assertThat(expensive).isEqualTo(cheap);
        assertThat(cheap.items()).singleElement().satisfies(item -> {
            assertThat(item.menuItemId()).isEqualTo(itemId);
            assertThat(item.quantity()).isEqualTo(2);
            assertThat(item.modifierIds()).containsExactly(modifierId);
            assertThat(item.specificationOptionIds()).containsExactly(optionId);
        });
    }

    @Test
    void ignoresClientMoneyAtOrderItemModifierAndSpecificationLevels() {
        UUID channelId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        String payload = """
                {
                  "brandId":"%s",
                  "orderType":"PICKUP",
                  "price":1,
                  "subtotal":2,
                  "discountTotal":3,
                  "deliveryFee":4,
                  "taxRate":5,
                  "taxTotal":6,
                  "grandTotal":7,
                  "total":8,
                  "items":[{
                    "menuItemId":"%s",
                    "quantity":1,
                    "basePrice":9,
                    "unitPrice":10,
                    "lineTotal":11,
                    "totalPrice":12,
                    "modifierPriceDelta":13,
                    "specificationPriceDelta":14,
                    "modifierIds":[],
                    "specificationOptionIds":[],
                    "modifiers":[{"priceDelta":15}],
                    "specifications":[{"priceDelta":16}]
                  }]
                }
                """.formatted(brandId, itemId);

        CreateOrderCommand command = map(channelId, null, payload);

        assertThat(command.items()).singleElement().satisfies(item -> {
            assertThat(item.menuItemId()).isEqualTo(itemId);
            assertThat(item.quantity()).isEqualTo(1);
            assertThat(item.modifierIds()).isEmpty();
            assertThat(item.specificationOptionIds()).isEmpty();
        });
    }

    @Test
    void internalClientFacingCommandsContainSelectionsButNoMoneyFields() {
        assertThat(componentNames(CreateOrderCommand.class))
                .doesNotContainAnyElementsOf(lowerCase(FORBIDDEN_MONEY_FIELDS));
        assertThat(componentNames(CreateOrderItemCommand.class))
                .doesNotContainAnyElementsOf(lowerCase(FORBIDDEN_MONEY_FIELDS));
        assertThat(componentNames(CreateOrderItemCommand.class))
                .containsExactlyInAnyOrder(
                        "menuitemid", "quantity", "modifierids", "specificationoptionids");
    }

    private static CreateOrderCommand map(
            UUID channelId, UUID accountId, String rawPayload) {
        return new JsonPlatformPayloadToOrderCommandMapper(new ObjectMapper()).map(
                new ExternalOrderCommand(channelId, accountId, "EXTERNAL-1", rawPayload));
    }

    private static String payload(UUID brandId, UUID outletId, UUID itemId,
            UUID modifierId, UUID optionId, String unitPrice, String subtotal,
            String taxTotal, String grandTotal) {
        return """
                {
                  "brandId":"%s",
                  "outletId":"%s",
                  "orderType":"PLATFORM_DELIVERY",
                  "subtotal":%s,
                  "discountTotal":%s,
                  "deliveryFee":%s,
                  "taxTotal":%s,
                  "grandTotal":%s,
                  "items":[{
                    "menuItemId":"%s",
                    "quantity":2,
                    "unitPrice":%s,
                    "lineTotal":%s,
                    "modifierIds":["%s"],
                    "specificationOptionIds":["%s"]
                  }]
                }
                """.formatted(brandId, outletId, subtotal, unitPrice, unitPrice,
                taxTotal, grandTotal, itemId, unitPrice, grandTotal, modifierId, optionId);
    }

    private static Set<String> componentNames(Class<?> recordType) {
        return Arrays.stream(recordType.getRecordComponents())
                .map(RecordComponent::getName)
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    private static Set<String> lowerCase(Set<String> values) {
        return values.stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }
}
