package com.ikal.ops.security.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record BiometricChallengeRequest(@NotNull UUID deviceId) {}
