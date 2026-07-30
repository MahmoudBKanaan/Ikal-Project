package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class NamingConventionsDocumentationTest {

    private static final Path NAMING_DOC = Path.of("docs/architecture/NAMING_CONVENTIONS.md");

    @Test
    void namingConventionsDocumentKnowledgeBaseRules() throws IOException {
        String documentation = Files.readString(NAMING_DOC);

        assertThat(NAMING_DOC).exists().isRegularFile();
        assertThat(documentation)
                .contains("Naming Conventions")
                .contains("com.ikal.ops")
                .contains("domain")
                .contains("repository")
                .contains("service")
                .contains("api")
                .contains("dto")
                .contains("mapper")
                .contains("event")
                .contains("Create<Entity>Request")
                .contains("/api/v1")
                .contains("lowercase snake_case")
                .contains("V<version>__lowercase_snake_case_description.sql");
    }
}
