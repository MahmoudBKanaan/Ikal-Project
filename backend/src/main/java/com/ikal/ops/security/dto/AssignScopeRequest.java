package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record AssignScopeRequest(
        @NotNull UUID accessScopeId
) {
}
