package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DatabaseConstraintsStrategyDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/DATABASE_CONSTRAINTS_STRATEGY.md");

    @Test
    void databaseConstraintsStrategyDocumentsKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC);

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Database Constraints Strategy")
                .contains("Primary Keys")
                .contains("Add UUID primary keys for all new tables")
                .contains("Foreign Keys")
                .contains("Ownership And Scope Constraints")
                .contains("Audit Columns")
                .contains("Uniqueness")
                .contains("Check Constraints")
                .contains("Add database constraints for nonblank bilingual names")
                .contains("Add database constraints for valid status values where practical")
                .contains("Add database constraints for latitude and longitude ranges")
                .contains("Add database constraints for nonnegative money values")
                .contains("Add database constraints for nonnegative quantity values")
                .contains("Add database constraints for optimistic-lock version values")
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains(
                        "Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently")
                .contains("Indexes")
                .contains("Flyway Rules");
    }
}
