package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import java.util.UUID;

public record CreateMenuItemCommand(
        UUID brandId,
        UUID menuId,
        UUID menuCategoryId,
        UUID productId,
        UUID productVariantId,
        String displayNameEn,
        String displayNameAr,
        String descriptionEn,
        String descriptionAr,
        String imageFileId,
        Integer estimatedPrepMinutes,
        KitchenStationType preparationStation,
        UUID kitchenId,
        Integer caloriesKcal) {

    public CreateMenuItemCommand(
            UUID brandId, UUID menuId, UUID menuCategoryId, UUID productId,
            UUID productVariantId, String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, KitchenStationType preparationStation,
            UUID kitchenId) {
        this(brandId, menuId, menuCategoryId, productId, productVariantId,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, kitchenId, null);
    }

    public CreateMenuItemCommand(
            UUID brandId, UUID menuId, UUID menuCategoryId, UUID productId,
            String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, KitchenStationType preparationStation) {
        this(brandId, menuId, menuCategoryId, productId, null,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, null, null);
    }
}
