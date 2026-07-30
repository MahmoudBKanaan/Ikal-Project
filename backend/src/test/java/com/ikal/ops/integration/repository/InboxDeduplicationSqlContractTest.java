package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class InboxDeduplicationSqlContractTest {
    @Test
    void databaseAndClaimUseTheSameAtomicExternalIdentity() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V113__create_inbox_events.sql"),
                StandardCharsets.UTF_8);
        String repository = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/integration/repository/"
                        + "JdbcInboxEventDeduplicationRepository.java"), StandardCharsets.UTF_8);

        assertThat(migration).contains("UNIQUE (provider, external_event_id)");
        assertThat(repository)
                .contains("ON CONFLICT (provider, external_event_id) DO NOTHING")
                .contains("RETURNING id");
    }
}
