package com.ikal.ops.platformorder.dto;

import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import java.util.UUID;

public record PlatformPayloadIngestionResult(
        UUID payloadId, UUID orderId, PlatformPayloadStatus status, boolean duplicate) { }
