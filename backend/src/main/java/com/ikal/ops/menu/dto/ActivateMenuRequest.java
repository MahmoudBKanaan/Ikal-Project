package com.ikal.ops.menu.dto;

import jakarta.validation.constraints.NotNull;

public record ActivateMenuRequest(@NotNull Long version) {}
