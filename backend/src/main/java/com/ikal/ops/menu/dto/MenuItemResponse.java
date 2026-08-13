package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import com.ikal.ops.menu.domain.MenuItemStatus;
import java.util.UUID;

public record MenuItemResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID brandId,
        UUID menuId,
        UUID menuCategoryId,
        UUID productId,
        String displayNameEn,
        String displayNameAr,
        String descriptionEn,
        String descriptionAr,
        String imageFileId,
        Integer caloriesKcal,
        Integer estimatedPrepMinutes,
        KitchenStationType preparationStation,
        MenuItemStatus status) {

    public MenuItemResponse(
            UUID id,
            UUID ikalCompanyId,
            UUID brandId,
            UUID menuId,
            UUID menuCategoryId,
            UUID productId,
            String displayNameEn,
            String displayNameAr,
            String descriptionEn,
            String descriptionAr,
            String imageFileId,
            Integer estimatedPrepMinutes,
            KitchenStationType preparationStation,
            MenuItemStatus status) {
        this(id, ikalCompanyId, brandId, menuId, menuCategoryId, productId,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, null, estimatedPrepMinutes, preparationStation, status);
    }
}
