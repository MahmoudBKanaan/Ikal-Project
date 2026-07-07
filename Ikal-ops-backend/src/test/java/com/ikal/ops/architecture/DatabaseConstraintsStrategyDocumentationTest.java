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
                .contains("Foreign Keys")
                .contains("Ownership And Scope Constraints")
                .contains("Audit Columns")
                .contains("Uniqueness")
                .contains("Check Constraints")
                .contains("Indexes")
                .contains("Flyway Rules");
    }
}
