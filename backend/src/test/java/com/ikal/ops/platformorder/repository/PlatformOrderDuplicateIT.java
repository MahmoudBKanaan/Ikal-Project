package com.ikal.ops.platformorder.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.support.BaseIntegrationTest;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class PlatformOrderDuplicateIT extends BaseIntegrationTest {
    private static final UUID IKAL_APP = UUID.fromString(
            "00000000-0000-0000-0000-000000000301");
    private static final UUID IN_BRANCH = UUID.fromString(
            "00000000-0000-0000-0000-000000000302");
    private static final String HASH = "a".repeat(64);

    private JdbcTemplate jdbc;
    private JdbcPlatformOrderPayloadRepository repository;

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
        repository = new JdbcPlatformOrderPayloadRepository(jdbc);
    }

    @Test
    void simultaneousDuplicateClaimsProduceOneWinnerAndOneStoredPayload() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        CompletableFuture<Optional<com.ikal.ops.platformorder.domain.PlatformOrderPayload>> first =
                CompletableFuture.supplyAsync(() -> claimAfter(start, IKAL_APP, "EXT-CONCURRENT"));
        CompletableFuture<Optional<com.ikal.ops.platformorder.domain.PlatformOrderPayload>> second =
                CompletableFuture.supplyAsync(() -> claimAfter(start, IKAL_APP, "EXT-CONCURRENT"));

        var results = java.util.List.of(first.get(10, TimeUnit.SECONDS),
                second.get(10, TimeUnit.SECONDS));

        assertThat(results).filteredOn(Optional::isPresent).hasSize(1);
        assertThat(results).filteredOn(Optional::isEmpty).hasSize(1);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM platform_order_payloads
                WHERE sales_channel_id=? AND integration_account_id IS NULL
                  AND external_order_id='EXT-CONCURRENT'
                """, Long.class, IKAL_APP)).isEqualTo(1L);
    }

    @Test
    void sameExternalOrderIdOnDifferentSalesChannelsIsNotADuplicate() {
        assertThat(repository.claim(IKAL_APP, null, "EXT-SHARED", "{}", HASH)).isPresent();
        assertThat(repository.claim(IN_BRANCH, null, "EXT-SHARED", "{}", HASH)).isPresent();

        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM platform_order_payloads WHERE external_order_id='EXT-SHARED'
                """, Long.class)).isEqualTo(2L);
    }

    private Optional<com.ikal.ops.platformorder.domain.PlatformOrderPayload> claimAfter(
            CyclicBarrier start, UUID channel, String externalId) {
        try {
            start.await(5, TimeUnit.SECONDS);
            return repository.claim(channel, null, externalId, "{}", HASH);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
