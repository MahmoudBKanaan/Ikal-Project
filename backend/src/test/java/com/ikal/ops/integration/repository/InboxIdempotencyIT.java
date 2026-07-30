package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.support.BaseIntegrationTest;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class InboxIdempotencyIT extends BaseIntegrationTest {
    private static final String HASH = "a".repeat(64);
    private static final Instant RECEIVED = Instant.parse("2026-07-14T10:00:00Z");

    private JdbcTemplate jdbc;
    private JdbcInboxEventDeduplicationRepository repository;

    @BeforeEach
    void setUp() {
        Flyway flyway = Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(postgresJdbcUrl());
        dataSource.setUsername(postgresUsername());
        dataSource.setPassword(postgresPassword());
        jdbc = new JdbcTemplate(dataSource);
        repository = new JdbcInboxEventDeduplicationRepository(jdbc);
    }

    @Test
    void simultaneousRedeliveriesProduceOneClaimAndOneInboxRow() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        CompletableFuture<Optional<InboxEventClaim>> first = CompletableFuture.supplyAsync(
                () -> claimAfter(start, "JAHEZ", "evt-concurrent"));
        CompletableFuture<Optional<InboxEventClaim>> second = CompletableFuture.supplyAsync(
                () -> claimAfter(start, "JAHEZ", "evt-concurrent"));

        var results = java.util.List.of(first.get(10, TimeUnit.SECONDS),
                second.get(10, TimeUnit.SECONDS));

        assertThat(results).filteredOn(Optional::isPresent).hasSize(1);
        assertThat(results).filteredOn(Optional::isEmpty).hasSize(1);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM inbox_events
                WHERE provider='JAHEZ' AND external_event_id='evt-concurrent'
                """, Long.class)).isEqualTo(1L);
        InboxEventClaim stored = repository.findByExternalIdentity("JAHEZ", "evt-concurrent");
        assertThat(stored.payloadHash()).isEqualTo(HASH);
        assertThat(stored.status().name()).isEqualTo("RECEIVED");
    }

    @Test
    void sameExternalEventIdFromDifferentProvidersIsIndependent() {
        assertThat(repository.claim("JAHEZ", "evt-shared", HASH, RECEIVED)).isPresent();
        assertThat(repository.claim("HUNGERSTATION", "evt-shared", HASH, RECEIVED)).isPresent();

        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM inbox_events WHERE external_event_id='evt-shared'
                """, Long.class)).isEqualTo(2L);
    }

    @Test
    void sequentialExactRedeliveryCannotInsertASecondRow() {
        assertThat(repository.claim("JAHEZ", "evt-١٢٣", HASH, RECEIVED)).isPresent();
        assertThat(repository.claim("JAHEZ", "evt-١٢٣", HASH, RECEIVED.plusSeconds(30))).isEmpty();

        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM inbox_events
                WHERE provider='JAHEZ' AND external_event_id='evt-١٢٣'
                """, Long.class)).isEqualTo(1L);
    }

    private Optional<InboxEventClaim> claimAfter(
            CyclicBarrier start, String provider, String externalEventId) {
        try {
            start.await(5, TimeUnit.SECONDS);
            return repository.claim(provider, externalEventId, HASH, RECEIVED);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
