package com.ikal.ops.order.dto;

import java.util.List;

/** Versioned server action set used to reject stale order-board commands. */
public record OrderAllowedActionsResponse(
        Long version, List<OrderManagementAction> validActions) {
    public OrderAllowedActionsResponse {
        validActions = List.copyOf(validActions);
    }
}
