package com.ikal.ops.customer.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerProfileImageUploadResult(
        UUID profileImageFileId,
        String profileImageUrl,
        Instant profileImageUrlExpiresAt) {
}
