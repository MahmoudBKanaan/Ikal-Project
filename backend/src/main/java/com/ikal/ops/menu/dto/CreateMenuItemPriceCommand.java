package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateMenuItemPriceCommand(
        UUID menuItemId,
        UUID outletId,
        UUID salesChannelId,
        BigDecimal price,
        String currency,
        boolean taxIncluded,
        LocalDate validFrom,
        LocalDate validTo) {
}
