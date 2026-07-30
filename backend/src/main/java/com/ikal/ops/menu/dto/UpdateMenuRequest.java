package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateMenuRequest(
        @NotBlank String nameEn,
        @NotBlank String nameAr) {

    public UpdateMenuCommand toCommand() {
        return new UpdateMenuCommand(nameEn, nameAr);
    }
}
