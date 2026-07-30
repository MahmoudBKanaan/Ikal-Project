package com.ikal.ops.menu.dto;

import java.util.List;

public record PublicMenuItemDetailResponse(
        PublicMenuItemResponse item,
        List<MenuItemPriceResponse> prices,
        List<PublicModifierGroupResponse> modifierGroups,
        List<PublicModifierResponse> modifiers,
        List<PublicItemSpecificationResponse> specifications,
        List<PublicItemSpecificationOptionResponse> specificationOptions,
        List<BranchAvailabilityResponse> availability) {

    public PublicMenuItemDetailResponse {
        prices = List.copyOf(prices);
        modifierGroups = List.copyOf(modifierGroups);
        modifiers = List.copyOf(modifiers);
        specifications = List.copyOf(specifications);
        specificationOptions = List.copyOf(specificationOptions);
        availability = List.copyOf(availability);
    }
}
