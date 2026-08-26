package com.ikal.ops.integration.dto;

import com.ikal.ops.integration.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class IntegrationManagementDtos {
    private IntegrationManagementDtos() { }

    public record ProviderResponse(UUID id, String code, String nameEn, String nameAr,
            IntegrationProviderType type, IntegrationProviderStatus status) {
        public static ProviderResponse from(IntegrationProvider value) {
            return new ProviderResponse(value.getId(), value.getCode(), value.getNameEn(),
                    value.getNameAr(), value.getType(), value.getStatus());
        }
    }

    public record CreateAccountRequest(
            @NotNull UUID providerId,
            UUID legalEntityId,
            UUID brandId,
            @NotBlank @Size(max = 255) String externalAccountId,
            @NotBlank @Size(max = 255) String displayName,
            @NotBlank @Size(max = 512) @Pattern(regexp = "secret://\\S+") String credentialSecretRef,
            IntegrationAccountStatus status) { }

    public record UpdateAccountRequest(
            UUID legalEntityId,
            UUID brandId,
            @Size(min = 1, max = 255) String displayName,
            @Size(min = 10, max = 512) @Pattern(regexp = "secret://\\S+") String credentialSecretRef,
            IntegrationAccountStatus status) { }

    public record AccountResponse(UUID id, UUID providerId, UUID legalEntityId, UUID brandId,
            String externalAccountId, String displayName, boolean credentialConfigured,
            IntegrationAccountStatus status, Instant createdAt, Instant updatedAt) {
        public static AccountResponse from(IntegrationAccount value) {
            return new AccountResponse(value.getId(), value.getProviderId(), value.getLegalEntityId(),
                    value.getBrandId(), value.getExternalAccountId(), value.getDisplayName(),
                    true, value.getStatus(), value.getCreatedAt(), value.getUpdatedAt());
        }
    }

    public record OutboxSummaryResponse(UUID id, String aggregateType, UUID aggregateId,
            String eventType, OutboxStatus status, int attemptCount, List<String> allowedActions,
            Instant nextAttemptAt,
            String lastError, Instant createdAt) {
        public static OutboxSummaryResponse from(OutboxEvent value) {
            return new OutboxSummaryResponse(value.getId(), value.getAggregateType(),
                    value.getAggregateId(), value.getEventType(), value.getStatus(),
                    value.getAttemptCount(), allowedActions(value.getStatus()),
                    value.getNextAttemptAt(), value.getLastError(),
                    value.getCreatedAt());
        }

        private static List<String> allowedActions(OutboxStatus status) {
            List<String> actions = new java.util.ArrayList<>();
            if (status == OutboxStatus.FAILED || status == OutboxStatus.DEAD_LETTER) {
                actions.add("RETRY");
            }
            if (status != OutboxStatus.PUBLISHED && status != OutboxStatus.DEAD_LETTER) {
                actions.add("DEAD_LETTER");
            }
            return List.copyOf(actions);
        }
    }

    public record OutboxDetailResponse(OutboxSummaryResponse event, boolean rawPayloadAvailable,
            boolean rawPayloadAuthorized, String payloadJson, Instant deadLetteredAt,
            String deadLetterReason) { }

    public record InboxSummaryResponse(UUID id, String provider, String externalEventId,
            InboxStatus status, Instant receivedAt, Instant createdAt) {
        public static InboxSummaryResponse from(InboxEvent value) {
            return new InboxSummaryResponse(value.getId(), value.getProvider(),
                    value.getExternalEventId(), value.getStatus(), value.getReceivedAt(),
                    value.getCreatedAt());
        }
    }

    public record InboxDetailResponse(InboxSummaryResponse event, String payloadHash,
            boolean rawPayloadRetained) { }

    public record DeadLetterRequest(@NotBlank @Size(max = 500) String reason) { }

    public record ProviderHealthResponse(UUID providerId, String code, String status,
            long activeAccounts, long errorAccounts) { }

    public record IntegrationHealthResponse(String status, String environment, Instant checkedAt,
            long failedOutboxEvents, long deadLetterEvents, long failedInboxEvents,
            List<ProviderHealthResponse> providers) { }
}
