package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.PriceStatus;
import java.time.LocalDate;
import java.util.UUID;

public record MenuItemPriceResponse(
        UUID id,
        UUID menuItemId,
        UUID outletId,
        UUID salesChannelId,
        String price,
        String currency,
        boolean taxIncluded,
        LocalDate validFrom,
        LocalDate validTo,
        PriceStatus status,
        Long version) {
    public MenuItemPriceResponse(
            UUID id,
            UUID menuItemId,
            UUID outletId,
            UUID salesChannelId,
            java.math.BigDecimal price,
            String currency,
            boolean taxIncluded,
            LocalDate validFrom,
            LocalDate validTo,
            PriceStatus status) {
        this(
                id,
                menuItemId,
                outletId,
                salesChannelId,
                price == null ? null : price.toPlainString(),
                currency,
                taxIncluded,
                validFrom,
                validTo,
                status,
                null);
    }
}
