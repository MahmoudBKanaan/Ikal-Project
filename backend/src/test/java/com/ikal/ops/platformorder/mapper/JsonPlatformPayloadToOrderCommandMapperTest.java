package com.ikal.ops.platformorder.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JsonPlatformPayloadToOrderCommandMapperTest {
    @Test
    void mapsSelectionsAndArabicNoteIntoInternalCommandWithoutExternalMoney() {
        UUID channel=UUID.randomUUID(), account=UUID.randomUUID(), brand=UUID.randomUUID();
        UUID outlet=UUID.randomUUID(), item=UUID.randomUUID(), modifier=UUID.randomUUID();
        String json="""
                {"brandId":"%s","outletId":"%s","orderType":"PLATFORM_DELIVERY",
                 "customerNote":"بدون بصل","subtotal":1,"grandTotal":2,"items":[
                   {"menuItemId":"%s","quantity":2,"unitPrice":0.01,
                    "modifierIds":["%s"],"specificationOptionIds":[]}]}
                """.formatted(brand,outlet,item,modifier);

        CreateOrderCommand command=mapper().map(
                new ExternalOrderCommand(channel,account,"EXT-1",json));

        assertThat(command.brandId()).isEqualTo(brand);
        assertThat(command.salesChannelId()).isEqualTo(channel);
        assertThat(command.integrationAccountId()).isEqualTo(account);
        assertThat(command.orderType()).isEqualTo(OrderType.PLATFORM_DELIVERY);
        assertThat(command.customerNote()).isEqualTo("بدون بصل");
        assertThat(command.items()).singleElement().satisfies(mapped -> {
            assertThat(mapped.menuItemId()).isEqualTo(item);
            assertThat(mapped.quantity()).isEqualTo(2);
            assertThat(mapped.modifierIds()).containsExactly(modifier);
        });
        assertThat(Arrays.stream(CreateOrderCommand.class.getRecordComponents())
                .map(RecordComponent::getName)).doesNotContain(
                        "subtotal","discountTotal","deliveryFee","taxTotal","grandTotal",
                        "unitPrice","totalPrice");
    }

    @Test
    void rejectsMissingSelectionsInvalidQuantityAndUnsafeNote() {
        UUID brand=UUID.randomUUID(), channel=UUID.randomUUID(), item=UUID.randomUUID();
        assertThatThrownBy(() -> mapper().map(new ExternalOrderCommand(channel,null,"EXT-1",
                "{\"brandId\":\""+brand+"\",\"orderType\":\"PLATFORM_DELIVERY\",\"items\":[]}")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("items are required");
        String invalid="{\"brandId\":\""+brand+"\",\"orderType\":\"PLATFORM_DELIVERY\","
                + "\"items\":[{\"menuItemId\":\""+item+"\",\"quantity\":0}]}";
        assertThatThrownBy(() -> mapper().map(new ExternalOrderCommand(channel,null,"EXT-1",invalid)))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("quantity is invalid");
        String unsafe="{\"brandId\":\""+brand+"\",\"orderType\":\"PLATFORM_DELIVERY\","
                + "\"customerNote\":\"<script>x</script>\",\"items\":[{\"menuItemId\":\""
                +item+"\",\"quantity\":1}]}";
        assertThatThrownBy(() -> mapper().map(new ExternalOrderCommand(channel,null,"EXT-1",unsafe)))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("customerNote is invalid");
    }

    private static JsonPlatformPayloadToOrderCommandMapper mapper() {
        return new JsonPlatformPayloadToOrderCommandMapper(new ObjectMapper());
    }
}
