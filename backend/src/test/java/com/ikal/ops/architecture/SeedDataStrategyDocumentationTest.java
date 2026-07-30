package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SeedDataStrategyDocumentationTest {

    private static final Path STRATEGY_DOC = Path.of("docs/database/SEED_DATA_STRATEGY.md");

    @Test
    void seedDataStrategyDocumentsKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(STRATEGY_DOC).replaceAll("\\s+", " ");

        assertThat(STRATEGY_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Seed Data Strategy")
                .contains("Stable permissions and permission codes")
                .contains("Stable system roles")
                .contains("Flyway migrations")
                .contains("V<n>__seed_<area>_<purpose>.sql")
                .contains("INSERT ... ON CONFLICT")
                .contains("Production and staging seed data")
                .contains("Local and dev fake data")
                .contains("must not bypass the security model")
                .contains("Ownership And Scope")
                .contains("LasTapas, Papel, and Tillit must not be inserted by Flyway as current seed brands")
                .contains("four SKB v3 current brands")
                .contains("SH’Hala, SHabab, CheesyPal, and Luqma");
    }
}
