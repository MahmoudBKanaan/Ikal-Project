package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards the IFM-48 event-history and duplicate-protection database contract. */
@Tag("unit")
class PlatformOrderEventAnomalyMigrationTest {

    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V227__retain_platform_order_event_anomalies.sql");

    @Test
    void shouldRetainSequencedDuplicateExternalIdsForOperatorInspection() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("DROP CONSTRAINT uq_platform_order_external_key")
                .contains("uq_platform_order_unsequenced_external_key")
                .contains("WHERE event_sequence IS NULL")
                .contains("ix_platform_order_external_history")
                .contains("OUT_OF_ORDER")
                .contains("DUPLICATE_EXTERNAL_ID");
    }
}
