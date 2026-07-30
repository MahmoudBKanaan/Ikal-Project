package com.ikal.ops.integration.service;

import com.ikal.ops.integration.dto.InboxDeduplicationResult;
import java.time.Instant;

public interface InboxEventDeduplicationService {
    InboxDeduplicationResult claim(String provider, String externalEventId, String payloadHash,
            Instant receivedAt);
}
