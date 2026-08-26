package com.ikal.ops.security.dto;

import java.time.Instant;
import java.util.UUID;

public record BiometricChallengeResponse(UUID challengeId, Instant expiresAt) {}
