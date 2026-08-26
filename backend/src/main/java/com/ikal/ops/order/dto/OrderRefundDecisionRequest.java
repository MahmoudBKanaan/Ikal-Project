package com.ikal.ops.order.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrderRefundDecisionRequest(
        @NotBlank @NoControlCharacters @Size(min = 3, max = 1000) String reason) {
}
