package com.ikal.ops.customer.dto;

import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.CreateOrderItemCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Customer selections only. Authoritative prices, discounts, fees, tax, and totals are excluded. */
public record CreateCustomerOrderRequest(
        @NotNull UUID brandId,
        UUID outletId,
        UUID legalEntityId,
        UUID kitchenId,
        @NotNull UUID salesChannelId,
        @NotNull OrderType orderType,
        @Size(max = 200) String externalOrderId,
        @Size(max = 1000) String customerNote,
        @NotEmpty List<@Valid CreateCustomerOrderItemRequest> items) {

    public CreateOrderCommand toOrderCommand() {
        return new CreateOrderCommand(brandId, outletId, salesChannelId, null,
                externalOrderId, orderType, customerNote,
                items.stream().map(CreateCustomerOrderItemRequest::toCommand).toList());
    }

    public record CreateCustomerOrderItemRequest(
            @NotNull UUID menuItemId,
            int quantity,
            List<UUID> modifierIds,
            List<UUID> specificationOptionIds) {
        CreateOrderItemCommand toCommand() {
            return new CreateOrderItemCommand(
                    menuItemId, quantity, modifierIds, specificationOptionIds);
        }
    }
}
