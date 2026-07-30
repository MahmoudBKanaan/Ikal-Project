package com.ikal.ops.platformorder.repository;
import com.ikal.ops.platformorder.domain.PlatformOrderPayload;
import java.util.Optional;
import java.util.UUID;
public interface PlatformOrderPayloadRepository {
    Optional<PlatformOrderPayload> claim(UUID channelId, UUID accountId, String externalId,
            String rawPayload, String payloadHash);
    PlatformOrderPayload findByExternalKey(UUID channelId, UUID accountId, String externalId);
    Optional<String> findRestrictedRawPayloadById(UUID id);
    void markProcessing(UUID id);
    void markProcessed(UUID id, UUID orderId);
    void markFailed(UUID id);
}
