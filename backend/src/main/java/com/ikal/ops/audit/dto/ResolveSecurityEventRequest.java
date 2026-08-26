package com.ikal.ops.audit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveSecurityEventRequest(
        @NotBlank @Size(min = 3, max = 500) String reason
) {
    public ResolveSecurityEventRequest {
        reason = reason == null ? null : reason.trim();
    }
}
