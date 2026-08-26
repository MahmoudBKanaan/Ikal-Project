package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import java.util.UUID;

public record UpdateMenuItemCommand(
        UUID menuCategoryId,
        UUID productId,
        UUID productVariantId,
        boolean clearProduct,
        String displayNameEn,
        String displayNameAr,
        String descriptionEn,
        String descriptionAr,
        String imageFileId,
        Integer estimatedPrepMinutes,
        KitchenStationType preparationStation,
        UUID kitchenId,
        Long version,
        Integer caloriesKcal,
        boolean clearCalories) {

    public UpdateMenuItemCommand(
            UUID menuCategoryId, UUID productId, UUID productVariantId,
            boolean clearProduct, String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, KitchenStationType preparationStation,
            UUID kitchenId, Long version) {
        this(menuCategoryId, productId, productVariantId, clearProduct,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, kitchenId,
                version, null, false);
    }

    public UpdateMenuItemCommand(UUID menuCategoryId, UUID productId, UUID productVariantId,
            boolean clearProduct, String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, KitchenStationType preparationStation, Long version) {
        this(menuCategoryId, productId, productVariantId, clearProduct, displayNameEn,
                displayNameAr, descriptionEn, descriptionAr, imageFileId,
                estimatedPrepMinutes, preparationStation, null, version, null, false);
    }

    public UpdateMenuItemCommand(
            UUID menuCategoryId, UUID productId, boolean clearProduct,
            String displayNameEn, String displayNameAr,
            String descriptionEn, String descriptionAr, String imageFileId,
            Integer estimatedPrepMinutes, KitchenStationType preparationStation) {
        this(menuCategoryId, productId, null, clearProduct,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, null, null, null, false);
    }
}
