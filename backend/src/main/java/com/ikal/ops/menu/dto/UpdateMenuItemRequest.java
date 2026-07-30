package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.KitchenStationType;
import jakarta.validation.constraints.AssertFalse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.UUID;

public record UpdateMenuItemRequest(
        @NotNull UUID menuCategoryId,
        UUID productId,
        boolean clearProduct,
        @NotBlank String displayNameEn,
        @NotBlank String displayNameAr,
        @NotBlank String descriptionEn,
        @NotBlank String descriptionAr,
        String imageFileId,
        @NotNull @PositiveOrZero Integer estimatedPrepMinutes,
        KitchenStationType preparationStation) {

    @AssertFalse(message = "productId and clearProduct cannot both be supplied")
    public boolean isConflictingProductChange() {
        return clearProduct && productId != null;
    }

    public UpdateMenuItemCommand toCommand() {
        return new UpdateMenuItemCommand(
                menuCategoryId, productId, clearProduct,
                displayNameEn, displayNameAr, descriptionEn, descriptionAr,
                imageFileId, estimatedPrepMinutes, preparationStation);
    }
}
