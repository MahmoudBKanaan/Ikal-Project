package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.UUID;

public record SaudiMobileLoginChallengeResponse(
        UUID verificationId,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant expiresAt) {
}
