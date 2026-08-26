package com.ikal.ops.security.dto;

import java.time.Instant;
import java.util.UUID;

public record BiometricDeviceStatusResponse(
        boolean enrolled, UUID deviceId, Instant enrolledAt, String platform) {}
