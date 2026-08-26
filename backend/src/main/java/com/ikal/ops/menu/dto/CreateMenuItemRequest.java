package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

public record CreateMenuItemRequest(
        @NotNull UUID brandId,
        @NotNull UUID menuId,
        @NotNull UUID menuCategoryId,
        UUID productId,
        UUID productVariantId,
        @NotBlank String displayNameEn,
        @NotBlank String displayNameAr,
        @NotBlank String descriptionEn,
        @NotBlank String descriptionAr,
        String imageFileId,
        @NotNull @PositiveOrZero Integer estimatedPrepMinutes,
        KitchenStationType preparationStation,
        UUID kitchenId,
        @PositiveOrZero Integer caloriesKcal) {

    public CreateMenuItemCommand toCommand() {
        return new CreateMenuItemCommand(
                brandId, menuId, menuCategoryId, productId, productVariantId,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation, kitchenId,
                caloriesKcal);
    }
}
