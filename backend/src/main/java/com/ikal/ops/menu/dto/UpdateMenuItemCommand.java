package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import java.util.UUID;

public record UpdateMenuItemCommand(
        UUID menuCategoryId,
        UUID productId,
        boolean clearProduct,
        String displayNameEn,
        String displayNameAr,
        String descriptionEn,
        String descriptionAr,
        String imageFileId,
        Integer estimatedPrepMinutes,
        KitchenStationType preparationStation) {
}
