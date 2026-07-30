package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PostgresUtf8ConfigurationTest {

    private static final String UTF8_INITDB_ARGS =
            "POSTGRES_INITDB_ARGS: \"--encoding=UTF8 --locale=C.UTF-8\"";

    @Test
    void postgresCreationEntrypointsExplicitlyInitializeUtf8Databases() throws IOException {
        assertContainsUtf8InitdbArgs(Path.of("docker-compose.yml"));
        assertContainsUtf8InitdbArgs(Path.of("docker/docker-compose.local.yml"));
        assertContainsUtf8InitdbArgs(Path.of(".github/workflows/backend-ci.yml"));
    }

    @Test
    void testcontainersExplicitlyInitializesPostgresWithUtf8() throws IOException {
        Path support = Path.of("src/test/java/com/ikal/ops/support/PostgresTestcontainersSupport.java");

        assertThat(Files.readString(support, StandardCharsets.UTF_8))
                .contains(".withEnv(\"POSTGRES_INITDB_ARGS\", \"--encoding=UTF8 --locale=C.UTF-8\")");
    }

    private static void assertContainsUtf8InitdbArgs(Path path) throws IOException {
        assertThat(path).exists().isRegularFile();
        assertThat(Files.readString(path, StandardCharsets.UTF_8))
                .as("%s must initialize PostgreSQL with UTF-8 encoding", path)
                .contains(UTF8_INITDB_ARGS);
    }
}
