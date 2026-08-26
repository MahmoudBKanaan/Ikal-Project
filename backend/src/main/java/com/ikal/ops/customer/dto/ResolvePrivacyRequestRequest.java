package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.PrivacyRequestOutcome;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolvePrivacyRequestRequest(
        @NotNull PrivacyRequestOutcome outcome,
        @NotBlank @Size(min = 3, max = 2000) String reason,
        @Size(max = 2000) String notes,
        @AssertTrue boolean auditAcknowledged,
        @NotNull Long version) {
}
