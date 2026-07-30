package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DatabaseIndexesStrategyDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/DATABASE_INDEXES_STRATEGY.md");

    @Test
    void databaseIndexesStrategyDocumentsKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC);

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Database Indexes Strategy")
                .contains("ix_<table>_<column_or_rule>")
                .contains("Ownership and scope columns")
                .contains("Foreign keys used in joins")
                .contains("Status enum columns")
                .contains("Soft-delete columns")
                .contains("Audit and reporting timestamps")
                .contains("External provider identifiers")
                .contains("Idempotency keys")
                .contains("Flyway migrations")
                .contains("PostgreSQL Testcontainers")
                .contains("Add indexes on normalized search columns")
                .contains("V38__add_indexes_on_normalized_search_columns.sql");
    }
}
