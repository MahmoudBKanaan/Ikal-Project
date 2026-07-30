package com.ikal.ops.integration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.integration.domain.InboxStatus;
import com.ikal.ops.integration.repository.InboxEventClaim;
import com.ikal.ops.integration.repository.InboxEventDeduplicationRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultInboxEventDeduplicationServiceTest {
    private static final String HASH = "a".repeat(64);
    private static final Instant RECEIVED = Instant.parse("2026-07-14T10:00:00Z");
    @Mock InboxEventDeduplicationRepository repository;

    @Test
    void atomicallyClaimsFirstDeliveryUsingNormalizedProviderIdentity() {
        UUID id = UUID.randomUUID();
        when(repository.claim("JAHEZ", "evt-١٢٣", HASH, RECEIVED))
                .thenReturn(Optional.of(new InboxEventClaim(id, HASH, InboxStatus.RECEIVED)));

        var result = service().claim(" jahez ", " evt-١٢٣ ", HASH, RECEIVED);

        assertThat(result.inboxEventId()).isEqualTo(id);
        assertThat(result.duplicate()).isFalse();
        verify(repository, never()).findByExternalIdentity("JAHEZ", "evt-١٢٣");
    }

    @Test
    void returnsExistingStateForExactRedelivery() {
        UUID id = UUID.randomUUID();
        when(repository.claim("JAHEZ", "evt-1", HASH, RECEIVED)).thenReturn(Optional.empty());
        when(repository.findByExternalIdentity("JAHEZ", "evt-1"))
                .thenReturn(new InboxEventClaim(id, HASH, InboxStatus.PROCESSED));

        var result = service().claim("JAHEZ", "evt-1", HASH, RECEIVED);

        assertThat(result.duplicate()).isTrue();
        assertThat(result.status()).isEqualTo(InboxStatus.PROCESSED);
        assertThat(result.inboxEventId()).isEqualTo(id);
    }

    @Test
    void rejectsSameExternalIdentityWithChangedPayload() {
        when(repository.claim("JAHEZ", "evt-1", HASH, RECEIVED)).thenReturn(Optional.empty());
        when(repository.findByExternalIdentity("JAHEZ", "evt-1"))
                .thenReturn(new InboxEventClaim(UUID.randomUUID(), "b".repeat(64),
                        InboxStatus.PROCESSED));

        assertThatThrownBy(() -> service().claim("JAHEZ", "evt-1", HASH, RECEIVED))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("external event id was reused with different payload content");
    }

    private DefaultInboxEventDeduplicationService service() {
        return new DefaultInboxEventDeduplicationService(repository);
    }
}
