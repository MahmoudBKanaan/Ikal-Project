package com.ikal.ops.menu.dto;

import java.util.List;

public record PublicMenuCatalogResponse(
        PublicBrandResponse brand,
        List<PublicMenuResponse> menus,
        List<PublicMenuCategoryResponse> categories,
        List<PublicMenuItemResponse> items) {

    public PublicMenuCatalogResponse {
        menus = List.copyOf(menus);
        categories = List.copyOf(categories);
        items = List.copyOf(items);
    }
}
