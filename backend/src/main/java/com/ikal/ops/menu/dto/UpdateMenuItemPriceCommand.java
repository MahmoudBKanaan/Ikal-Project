package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateMenuItemPriceCommand(
        BigDecimal price,
        String currency,
        boolean taxIncluded,
        LocalDate validFrom,
        LocalDate validTo,
        Long version) {

    public UpdateMenuItemPriceCommand(
            BigDecimal price,
            String currency,
            boolean taxIncluded,
            LocalDate validFrom,
            LocalDate validTo) {
        this(price, currency, taxIncluded, validFrom, validTo, null);
    }
}
