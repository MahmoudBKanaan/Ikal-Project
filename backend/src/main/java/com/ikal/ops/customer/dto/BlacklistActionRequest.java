package com.ikal.ops.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BlacklistActionRequest(
        @NotBlank @Size(max = 2000) String reason) {
}
