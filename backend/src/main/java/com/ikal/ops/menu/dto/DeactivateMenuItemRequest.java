package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotBlank;

public record DeactivateMenuItemRequest(@NotBlank String reason) {
}
