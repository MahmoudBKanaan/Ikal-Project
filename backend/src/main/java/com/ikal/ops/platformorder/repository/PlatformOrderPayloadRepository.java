package com.ikal.ops.platformorder.repository;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import java.util.Optional;
import java.util.List;
import java.util.UUID;
public interface PlatformOrderPayloadRepository {
    Optional<PlatformOrderPayload> claim(UUID channelId, UUID accountId, String externalId,
            String rawPayload, String payloadHash);
    PlatformOrderPayload findByExternalKey(UUID channelId, UUID accountId, String externalId);
    Optional<String> findRestrictedRawPayloadById(UUID id);
    Optional<String> findRestrictedRawPayloadByIdAndCompanyId(UUID id, UUID companyId);
    Optional<PlatformOrderRecord> findRecordByIdAndCompanyId(UUID id, UUID companyId,
            boolean includeRaw);
    List<PlatformOrderRecord> search(UUID companyId, String providerCode, String externalOrderId,
            String status, int limit, int offset);
    long count(UUID companyId, String providerCode, String externalOrderId, String status);
    Optional<PlatformOrderPayload> claimWebhook(UUID companyId, UUID channelId, UUID accountId,
            String providerCode, String externalEventId, String externalOrderId, Long eventSequence,
            java.time.Instant providerOccurredAt, String rawPayload, String payloadHash);
    Optional<PlatformOrderRecord> findByProviderEvent(String providerCode, String externalEventId);
    Optional<PlatformOrderRecord> findOriginalByExternalOrder(UUID companyId, UUID channelId,
            UUID accountId, String externalOrderId, UUID excludingPayloadId);
    boolean advanceEventCursor(UUID accountId, long sequence, String externalEventId);
    void markProcessing(UUID id);
    void markProcessed(UUID id, UUID orderId);
    void markFailed(UUID id);
    void markFailed(UUID id, String failureCode, String error);
    void resetFailed(UUID id);
}
