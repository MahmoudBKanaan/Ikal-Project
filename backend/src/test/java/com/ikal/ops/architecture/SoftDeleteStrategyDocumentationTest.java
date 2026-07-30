package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SoftDeleteStrategyDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/SOFT_DELETE_STRATEGY.md");

    @Test
    void softDeleteStrategyDocumentsKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC);

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Soft Delete Strategy")
                .contains("deleted_at")
                .contains("deleted_by")
                .contains("markDeleted(UUID userId)")
                .contains("restore(UUID userId)")
                .contains("isDeleted()")
                .contains("Normal business reads must exclude soft-deleted rows")
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains("V35__add_soft_delete_columns_to_entity_tables.sql");
    }
}
