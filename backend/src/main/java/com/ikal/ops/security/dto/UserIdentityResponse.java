package com.ikal.ops.security.dto;

import com.ikal.ops.security.domain.LoginProvider;
import java.time.Instant;
import java.util.UUID;

public record UserIdentityResponse(
        UUID id,
        LoginProvider provider,
        String email,
        String phone,
        boolean verified,
        Instant linkedAt
) {
}
