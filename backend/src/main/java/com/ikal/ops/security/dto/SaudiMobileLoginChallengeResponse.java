package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;
import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonInclude;

public record SaudiMobileLoginChallengeResponse(
        UUID verificationId,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant expiresAt,
        @JsonInclude(JsonInclude.Include.NON_NULL) String developmentOtp) {

    public SaudiMobileLoginChallengeResponse(UUID verificationId, Instant expiresAt) {
        this(verificationId, expiresAt, null);
    }
}
