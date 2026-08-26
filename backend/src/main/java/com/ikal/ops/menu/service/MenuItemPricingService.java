package com.ikal.ops.menu.service;

import com.ikal.ops.menu.dto.CreateMenuItemPriceCommand;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import com.ikal.ops.menu.dto.MenuItemPriceContextResponse;
import com.ikal.ops.menu.dto.UpdateMenuItemPriceCommand;
import com.ikal.ops.security.CurrentUser;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface MenuItemPricingService {
    MenuItemPriceResponse createPrice(CreateMenuItemPriceCommand command, CurrentUser user);

    MenuItemPriceResponse updatePrice(
            UUID priceId, UpdateMenuItemPriceCommand command, CurrentUser user);

    MenuItemPriceResponse deactivatePrice(
            UUID priceId, String reason, Long version, CurrentUser user);

    MenuItemPriceResponse getPrice(UUID priceId, CurrentUser user);

    List<MenuItemPriceResponse> listPrices(UUID menuItemId, CurrentUser user);

    List<MenuItemPriceResponse> listPriceHistory(UUID menuItemId, CurrentUser user);

    MenuItemPriceContextResponse getPriceContext(UUID menuItemId, CurrentUser user);

    MenuItemPriceResponse resolveEffectivePrice(
            UUID menuItemId,
            UUID outletId,
            UUID salesChannelId,
            LocalDate effectiveDate,
            CurrentUser user);
}
