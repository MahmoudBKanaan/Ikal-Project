package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.InboxStatus;
import java.time.Instant;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcInboxEventDeduplicationRepository implements InboxEventDeduplicationRepository {
    private final JdbcTemplate jdbc;

    public JdbcInboxEventDeduplicationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<InboxEventClaim> claim(String provider, String externalEventId,
            String payloadHash, Instant receivedAt) {
        List<UUID> ids = jdbc.queryForList("""
                INSERT INTO inbox_events
                    (provider, external_event_id, payload_hash, status, received_at)
                VALUES (?, ?, ?, 'RECEIVED', ?)
                ON CONFLICT (provider, external_event_id) DO NOTHING
                RETURNING id
                """, UUID.class, provider, externalEventId, payloadHash, Timestamp.from(receivedAt));
        return ids.isEmpty() ? Optional.empty()
                : Optional.of(new InboxEventClaim(ids.getFirst(), payloadHash, InboxStatus.RECEIVED));
    }

    @Override
    public InboxEventClaim findByExternalIdentity(String provider, String externalEventId) {
        return jdbc.queryForObject("""
                SELECT id, payload_hash, status
                FROM inbox_events
                WHERE provider = ? AND external_event_id = ? AND deleted_at IS NULL
                """, (result, row) -> new InboxEventClaim(
                        result.getObject("id", UUID.class), result.getString("payload_hash"),
                        InboxStatus.valueOf(result.getString("status"))),
                provider, externalEventId);
    }
}
