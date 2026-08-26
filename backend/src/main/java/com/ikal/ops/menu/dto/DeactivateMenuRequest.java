package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DeactivateMenuRequest(@NotBlank String reason, @NotNull Long version) {
}
