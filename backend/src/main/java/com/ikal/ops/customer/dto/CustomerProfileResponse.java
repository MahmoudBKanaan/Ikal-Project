package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerStatus;
import java.time.Instant;
import java.util.UUID;

public record CustomerProfileResponse(
        UUID id,
        String fullName,
        String phone,
        String email,
        CustomerStatus status,
        Instant createdAt,
        UUID profileImageFileId,
        String profileImageUrl,
        Instant profileImageUrlExpiresAt) {
}
