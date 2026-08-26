package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateMenuRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr,
        @NotNull Long version) {

    public UpdateMenuCommand toCommand() {
        return new UpdateMenuCommand(nameEn, nameAr, version);
    }
}
