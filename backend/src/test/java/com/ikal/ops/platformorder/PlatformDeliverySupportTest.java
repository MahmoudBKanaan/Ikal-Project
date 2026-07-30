package com.ikal.ops.platformorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.platformorder.dto.ExternalOrderCommand;
import com.ikal.ops.platformorder.mapper.JsonPlatformPayloadToOrderCommandMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PlatformDeliverySupportTest {
    @Test
    void mapsPlatformDeliveryPayloadIntoTheInternalOrderCommand() {
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        String payload = """
                {"brandId":"%s","outletId":"%s","orderType":"platform_delivery",
                 "customerNote":"التوصيل إلى الباب","items":[{"menuItemId":"%s",
                 "quantity":2}]}
                """.formatted(brandId, outletId, menuItemId);

        CreateOrderCommand command = new JsonPlatformPayloadToOrderCommandMapper(
                new ObjectMapper()).map(new ExternalOrderCommand(
                        channelId, accountId, "PLATFORM-1001", payload));

        assertThat(command.orderType()).isEqualTo(OrderType.PLATFORM_DELIVERY);
        assertThat(command.brandId()).isEqualTo(brandId);
        assertThat(command.outletId()).isEqualTo(outletId);
        assertThat(command.salesChannelId()).isEqualTo(channelId);
        assertThat(command.integrationAccountId()).isEqualTo(accountId);
        assertThat(command.externalOrderId()).isEqualTo("PLATFORM-1001");
        assertThat(command.customerNote()).isEqualTo("التوصيل إلى الباب");
        assertThat(command.items()).singleElement().satisfies(item -> {
            assertThat(item.menuItemId()).isEqualTo(menuItemId);
            assertThat(item.quantity()).isEqualTo(2);
        });
    }

    @Test
    void platformDeliveryRequiresDispatchBeforeCompletion() {
        Order order = readyPlatformDeliveryOrder();

        assertThatThrownBy(order::complete)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("delivery order must be out for delivery");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.READY);

        order.markOutForDelivery();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.OUT_FOR_DELIVERY);
        order.complete();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void platformDeliveryCannotDispatchBeforeReadyWithoutChangingState() {
        Order order = platformDeliveryOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();

        assertThatThrownBy(order::markOutForDelivery)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be READY but was ACCEPTED");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
    }

    @Test
    void databaseConstraintsIncludePlatformDeliveryAndDispatchStatus() throws Exception {
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains(
                "order_type IN('PICKUP','DELIVERY','DINE_IN','DRIVE_THROUGH',"
                        + "'PLATFORM_DELIVERY')");
        assertThat(migration).contains("'READY','OUT_FOR_DELIVERY','COMPLETED'");
    }

    private static Order readyPlatformDeliveryOrder() {
        Order order = platformDeliveryOrder();
        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        order.accept();
        order.sendToKitchen();
        order.markPreparing();
        order.markReady();
        return order;
    }

    private static Order platformDeliveryOrder() {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                OrderType.PLATFORM_DELIVERY, new BigDecimal("100.0000"), BigDecimal.ZERO,
                new BigDecimal("12.0000"), new BigDecimal("15.0000"),
                new BigDecimal("127.0000"), "SAR", null);
    }
}
