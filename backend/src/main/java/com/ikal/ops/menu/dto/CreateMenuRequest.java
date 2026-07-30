package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateMenuRequest(
        @NotNull UUID brandId,
        @NotBlank String nameEn,
        @NotBlank String nameAr) {

    public CreateMenuCommand toCommand() {
        return new CreateMenuCommand(brandId, nameEn, nameAr);
    }
}
