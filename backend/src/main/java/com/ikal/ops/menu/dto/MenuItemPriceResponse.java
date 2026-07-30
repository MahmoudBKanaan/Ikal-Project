package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.PriceStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record MenuItemPriceResponse(
        UUID id,
        UUID menuItemId,
        UUID outletId,
        UUID salesChannelId,
        BigDecimal price,
        String currency,
        boolean taxIncluded,
        LocalDate validFrom,
        LocalDate validTo,
        PriceStatus status) {
}
