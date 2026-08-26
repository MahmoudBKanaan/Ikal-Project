package com.ikal.ops.recruitment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record JobLifecycleRequest(@NotNull @PositiveOrZero Long version) {}
