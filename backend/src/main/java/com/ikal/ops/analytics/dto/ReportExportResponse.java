package com.ikal.ops.analytics.dto;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;

public record ReportExportResponse(
        UUID id,
        String reportCode,
        String status,
        long rowCount,
        UUID fileAssetId,
        String filename,
        String contentType,
        long sizeBytes,
        URI downloadUrl,
        Instant downloadUrlExpiresAt,
        Instant createdAt,
        Instant completedAt,
        Instant expiresAt) {}
