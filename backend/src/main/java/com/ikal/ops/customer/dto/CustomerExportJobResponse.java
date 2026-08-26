package com.ikal.ops.customer.dto;

import java.time.Instant;
import java.util.UUID;

public record CustomerExportJobResponse(
    UUID id,
    String status,
    long rowCount,
    String filename,
    String contentType,
    long sizeBytes,
    Instant createdAt,
    Instant completedAt,
    Instant expiresAt) {}
