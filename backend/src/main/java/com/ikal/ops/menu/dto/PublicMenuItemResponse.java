package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import java.util.UUID;

public record PublicMenuItemResponse(
        UUID id,
        UUID brandId,
        UUID menuId,
        UUID menuCategoryId,
        String displayNameEn,
        String displayNameAr,
        String displayName,
        String descriptionEn,
        String descriptionAr,
        String displayDescription,
        String imageFileId,
        Integer caloriesKcal,
        Integer estimatedPrepMinutes,
        KitchenStationType preparationStation,
        String imageUrl) {

    public PublicMenuItemResponse(
            UUID id,
            UUID brandId,
            UUID menuId,
            UUID menuCategoryId,
            String displayNameEn,
            String displayNameAr,
            String displayName,
            String descriptionEn,
            String descriptionAr,
            String displayDescription,
            String imageFileId,
            Integer caloriesKcal,
            Integer estimatedPrepMinutes,
            KitchenStationType preparationStation) {
        this(id, brandId, menuId, menuCategoryId, displayNameEn, displayNameAr,
                displayName, descriptionEn, descriptionAr, displayDescription,
                imageFileId, caloriesKcal, estimatedPrepMinutes, preparationStation, imageFileId);
    }

    public PublicMenuItemResponse(
            UUID id,
            UUID brandId,
            UUID menuId,
            UUID menuCategoryId,
            String displayNameEn,
            String displayNameAr,
            String displayName,
            String descriptionEn,
            String descriptionAr,
            String displayDescription,
            String imageFileId,
            Integer estimatedPrepMinutes,
            KitchenStationType preparationStation) {
        this(id, brandId, menuId, menuCategoryId, displayNameEn, displayNameAr,
                displayName, descriptionEn, descriptionAr, displayDescription,
                imageFileId, null, estimatedPrepMinutes, preparationStation, imageFileId);
    }
}
