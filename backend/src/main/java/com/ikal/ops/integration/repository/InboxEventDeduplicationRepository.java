package com.ikal.ops.integration.repository;

import java.time.Instant;
import java.util.Optional;

public interface InboxEventDeduplicationRepository {
    Optional<InboxEventClaim> claim(String provider, String externalEventId, String payloadHash,
            Instant receivedAt);
    InboxEventClaim findByExternalIdentity(String provider, String externalEventId);
}
