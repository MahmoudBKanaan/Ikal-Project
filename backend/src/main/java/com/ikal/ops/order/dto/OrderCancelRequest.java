package com.ikal.ops.order.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderCancelRequest(
        @NotBlank @NoControlCharacters @Size(min = 3, max = 500) String reason) {
}
