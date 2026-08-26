package com.ikal.ops.security.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;

/** Privacy-minimized session projection. Token hashes and secrets are never included. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record UserSessionResponse(
        UUID id, Instant issuedAt, Instant expiresAt, Instant lastUsedAt, boolean active) {}
