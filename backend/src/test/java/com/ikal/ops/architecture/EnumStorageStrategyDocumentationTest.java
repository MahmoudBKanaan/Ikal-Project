package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class EnumStorageStrategyDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/ENUM_STORAGE_STRATEGY.md");

    @Test
    void enumStorageStrategyDocumentsKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC);

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Enum Storage Strategy")
                .contains("@Enumerated(EnumType.STRING)")
                .contains("Never use ordinal enum storage")
                .contains("status varchar(50) not null")
                .contains("scope_type varchar(50) not null")
                .contains("Enum constants use uppercase snake case")
                .contains("APIs expose enum values as strings")
                .contains("Add database constraints for valid status values where practical")
                .contains("V30__add_valid_status_value_constraints.sql");
    }
}
