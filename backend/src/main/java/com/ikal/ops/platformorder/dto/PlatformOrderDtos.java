package com.ikal.ops.platformorder.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.ikal.ops.platformorder.domain.PlatformPayloadStatus;
import com.ikal.ops.platformorder.repository.PlatformOrderRecord;
import java.time.Instant;
import java.util.UUID;

public final class PlatformOrderDtos {
    private PlatformOrderDtos() { }

    public record WebhookResult(UUID payloadId, String outcome, PlatformPayloadStatus status,
            boolean duplicate, boolean outOfOrder) { }

    public record SummaryResponse(UUID id, String providerCode, String externalEventId,
            String externalOrderId, Long eventSequence, Instant providerOccurredAt,
            PlatformPayloadStatus status, UUID orderId, int processingAttemptCount,
            String failureCode, String eventDisposition, Instant createdAt) {
        public static SummaryResponse from(PlatformOrderRecord value) {
            return new SummaryResponse(value.id(), value.providerCode(), value.externalEventId(),
                    value.externalOrderId(), value.eventSequence(), value.providerOccurredAt(),
                    value.status(), value.orderId(), value.processingAttemptCount(),
                    value.failureCode(), disposition(value), value.createdAt());
        }

        private static String disposition(PlatformOrderRecord value) {
            if ("OUT_OF_ORDER".equals(value.failureCode())) return "OUT_OF_ORDER";
            if ("DUPLICATE_EXTERNAL_ID".equals(value.failureCode())) {
                return "DUPLICATE_EXTERNAL_ID";
            }
            return "ACCEPTED";
        }
    }

    public record DetailResponse(SummaryResponse summary, UUID salesChannelId,
            UUID integrationAccountId, String payloadHash, String lastError, Instant lastAttemptAt,
            boolean rawPayloadRestricted, boolean rawPayloadAuthorized, JsonNode rawPayload,
            MappingValidationResponse mappingValidation) { }

    public record MappingValidationResponse(boolean valid, String issue, UUID brandId,
            UUID outletId, int itemCount) { }
}
