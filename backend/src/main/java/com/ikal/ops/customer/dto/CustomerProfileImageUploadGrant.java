package com.ikal.ops.customer.dto;

import com.ikal.ops.file.dto.SignedUploadUrl;
import java.util.UUID;

public record CustomerProfileImageUploadGrant(
        UUID uploadRequestId,
        String safeDisplayFilename,
        SignedUploadUrl upload) {
}
