package com.ikal.ops.kitchen.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LifecycleReasonRequest(
        @NotBlank @NoControlCharacters @Size(max = 500) String reason
) {}
