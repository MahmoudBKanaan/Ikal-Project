package com.ikal.ops.order.dto;

import com.ikal.ops.order.domain.OrderType;
import java.util.List;
import java.util.UUID;

/** Internal server command; monetary values are deliberately absent and calculated downstream. */
public record CreateOrderCommand(
        UUID brandId,
        UUID outletId,
        UUID salesChannelId,
        UUID integrationAccountId,
        String externalOrderId,
        OrderType orderType,
        String customerNote,
        List<CreateOrderItemCommand> items) {
    public CreateOrderCommand {
        if (brandId == null) throw new IllegalArgumentException("brandId is required");
        if (salesChannelId == null) throw new IllegalArgumentException("salesChannelId is required");
        if (externalOrderId == null || externalOrderId.isBlank()) {
            throw new IllegalArgumentException("externalOrderId is required");
        }
        externalOrderId = externalOrderId.trim();
        if (orderType == null) throw new IllegalArgumentException("orderType is required");
        items = items == null ? List.of() : List.copyOf(items);
        if (items.isEmpty()) throw new IllegalArgumentException("items are required");
    }
}
