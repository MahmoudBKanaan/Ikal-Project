package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class OptimisticLockingStrategyDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/OPTIMISTIC_LOCKING_STRATEGY.md");

    @Test
    void optimisticLockingStrategyDocumentsKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC);

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Optimistic Locking Strategy")
                .contains("@Version")
                .contains("version bigint not null default 0")
                .contains("New persisted records start at version `0`")
                .contains("Each successful JPA update increments the version")
                .contains("Stale updates must fail")
                .contains("check (version >= 0)")
                .contains("Add database constraints for optimistic-lock version values")
                .contains("ikal_optimistic_lock_version")
                .contains("V34__add_optimistic_lock_version_constraints.sql");
    }
}
