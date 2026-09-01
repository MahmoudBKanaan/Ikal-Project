package com.ikal.ops.menu.dto;

import java.util.List;
import java.util.UUID;

public record PublicMenuCatalogResponse(
        PublicBrandResponse brand,
        List<PublicMenuResponse> menus,
        List<PublicMenuCategoryResponse> categories,
        List<PublicMenuItemResponse> items,
        List<PublicMenuItemDetailResponse> itemDetails,
        UUID salesChannelId) {

    public PublicMenuCatalogResponse(
            PublicBrandResponse brand,
            List<PublicMenuResponse> menus,
            List<PublicMenuCategoryResponse> categories,
            List<PublicMenuItemResponse> items,
            List<PublicMenuItemDetailResponse> itemDetails) {
        this(brand, menus, categories, items, itemDetails, null);
    }

    public PublicMenuCatalogResponse(
            PublicBrandResponse brand,
            List<PublicMenuResponse> menus,
            List<PublicMenuCategoryResponse> categories,
            List<PublicMenuItemResponse> items) {
        this(brand, menus, categories, items, List.of(), null);
    }

    public PublicMenuCatalogResponse {
        menus = List.copyOf(menus);
        categories = List.copyOf(categories);
        items = List.copyOf(items);
        itemDetails = List.copyOf(itemDetails);
    }
}
