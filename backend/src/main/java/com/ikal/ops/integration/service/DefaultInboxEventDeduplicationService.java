package com.ikal.ops.integration.service;

import com.ikal.ops.integration.domain.InboxEvent;
import com.ikal.ops.integration.dto.InboxDeduplicationResult;
import com.ikal.ops.integration.repository.InboxEventClaim;
import com.ikal.ops.integration.repository.InboxEventDeduplicationRepository;
import java.time.Instant;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class DefaultInboxEventDeduplicationService implements InboxEventDeduplicationService {
    private final InboxEventDeduplicationRepository repository;

    public DefaultInboxEventDeduplicationService(InboxEventDeduplicationRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
    }

    @Override
    public InboxDeduplicationResult claim(String provider, String externalEventId,
            String payloadHash, Instant receivedAt) {
        InboxEvent validated = new InboxEvent(provider, externalEventId, payloadHash);
        Instant received = Objects.requireNonNull(receivedAt, "receivedAt is required");
        InboxEventClaim claimed = repository.claim(validated.getProvider(),
                validated.getExternalEventId(), validated.getPayloadHash(), received).orElse(null);
        if (claimed != null) {
            return new InboxDeduplicationResult(claimed.id(), claimed.status(), false);
        }
        InboxEventClaim prior = repository.findByExternalIdentity(
                validated.getProvider(), validated.getExternalEventId());
        if (!prior.payloadHash().equals(validated.getPayloadHash())) {
            throw new IllegalStateException(
                    "external event id was reused with different payload content");
        }
        return new InboxDeduplicationResult(prior.id(), prior.status(), true);
    }
}
