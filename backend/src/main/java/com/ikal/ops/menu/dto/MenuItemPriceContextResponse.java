package com.ikal.ops.menu.dto;

import java.util.List;
import java.time.LocalDate;

public record MenuItemPriceContextResponse(
        String currency,
        LocalDate businessDate,
        List<MenuItemPriceContextOptionResponse> outlets,
        List<MenuItemPriceContextOptionResponse> salesChannels) {
    public MenuItemPriceContextResponse {
        outlets = List.copyOf(outlets);
        salesChannels = List.copyOf(salesChannels);
    }
}
