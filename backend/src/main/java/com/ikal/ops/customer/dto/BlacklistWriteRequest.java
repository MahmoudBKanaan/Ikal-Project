package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.BlacklistReasonCode;
import com.ikal.ops.security.ScopeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record BlacklistWriteRequest(
        @NotNull UUID customerId,
        @NotBlank @Size(max = 160) String caseName,
        @NotNull ScopeType scopeType,
        @NotNull UUID scopeId,
        @NotNull BlacklistReasonCode reasonCode,
        @NotBlank @Size(max = 2000) String reason,
        @NotBlank @Size(max = 4000) String evidence,
        Instant startsAt,
        Instant endsAt) {
}
