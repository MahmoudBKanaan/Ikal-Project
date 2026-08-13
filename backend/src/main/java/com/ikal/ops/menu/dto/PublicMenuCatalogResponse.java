package com.ikal.ops.menu.dto;

import java.util.List;

public record PublicMenuCatalogResponse(
        PublicBrandResponse brand,
        List<PublicMenuResponse> menus,
        List<PublicMenuCategoryResponse> categories,
        List<PublicMenuItemResponse> items,
        List<PublicMenuItemDetailResponse> itemDetails) {

    public PublicMenuCatalogResponse(
            PublicBrandResponse brand,
            List<PublicMenuResponse> menus,
            List<PublicMenuCategoryResponse> categories,
            List<PublicMenuItemResponse> items) {
        this(brand, menus, categories, items, List.of());
    }

    public PublicMenuCatalogResponse {
        menus = List.copyOf(menus);
        categories = List.copyOf(categories);
        items = List.copyOf(items);
        itemDetails = List.copyOf(itemDetails);
    }
}
