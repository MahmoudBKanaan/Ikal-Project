package com.ikal.ops.file.dto;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

/** Short-lived direct-upload target; required headers are covered by the provider signature. */
public record SignedUploadUrl(
        URI uploadUrl,
        Instant expiresAt,
        Map<String, String> requiredHeaders) {

    public SignedUploadUrl {
        requiredHeaders = Map.copyOf(requiredHeaders);
    }
}
