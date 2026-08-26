package com.ikal.ops.rating.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RatingModerationRequest(@NotBlank @Size(max=1000) String reason) {}
