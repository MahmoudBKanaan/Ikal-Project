package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DeactivateMenuItemPriceRequest(
        @NotBlank @Size(max = 500) String reason, @NotNull Long version) {
}
