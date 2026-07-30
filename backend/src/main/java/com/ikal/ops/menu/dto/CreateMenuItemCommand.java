package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import java.util.UUID;

public record CreateMenuItemCommand(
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
        KitchenStationType preparationStation) {
}
