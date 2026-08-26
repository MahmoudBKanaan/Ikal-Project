package com.ikal.ops.platformorder.repository;

import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import java.time.Instant;
import java.util.UUID;

/** Safe management projection. Raw JSON is loaded only by the restricted detail query. */
public record PlatformOrderRecord(
        UUID id, UUID ikalCompanyId, UUID salesChannelId, UUID integrationAccountId,
        String providerCode, String externalEventId, String externalOrderId, Long eventSequence,
        Instant providerOccurredAt, String payloadHash, PlatformPayloadStatus status, UUID orderId,
        int processingAttemptCount, String failureCode, String lastError, Instant lastAttemptAt,
        Instant createdAt, String rawPayloadJson) { }
