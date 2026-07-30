package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class TimestampStandardsDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/TIMESTAMP_STANDARDS.md");

    @Test
    void timestampStandardsDocumentKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC);

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Timestamp Standards")
                .contains("java.time.Instant")
                .contains("Do not use `LocalDateTime`")
                .contains("timestamptz")
                .contains("Persist instants as UTC")
                .contains("updated_at >= created_at")
                .contains("ISO-8601")
                .contains(
                        "Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently")
                .contains("V36__add_base_entity_audit_columns_consistently.sql");
    }
}
