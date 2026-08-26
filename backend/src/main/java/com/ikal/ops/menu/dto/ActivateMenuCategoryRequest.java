package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotNull;

public record ActivateMenuCategoryRequest(@NotNull Long version) {}
