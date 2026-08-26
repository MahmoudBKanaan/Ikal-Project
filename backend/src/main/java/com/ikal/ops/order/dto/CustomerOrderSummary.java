package com.ikal.ops.order.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Safe customer-facing order projection; payment and internal routing details are excluded. */
public record CustomerOrderSummary(
        UUID id,
        String orderNumber,
        UUID brandId,
        UUID outletId,
        String orderType,
        String status,
        BigDecimal grandTotal,
        String currency,
        Instant placedAt,
        UUID firstItemMenuItemId,
        String firstItemImageFileId) {
}
