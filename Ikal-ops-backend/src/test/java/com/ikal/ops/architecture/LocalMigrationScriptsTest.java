package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LocalMigrationScriptsTest {

    @Test
    void localFlywayScriptsRunMigrateAndValidateThroughMavenWrapper() throws IOException {
        String migrateScript = Files.readString(Path.of("scripts/flyway-migrate.ps1"));
        String validateScript = Files.readString(Path.of("scripts/flyway-validate.ps1"));

        assertThat(migrateScript)
                .contains("local-env.ps1")
                .contains(".\\mvnw.cmd flyway:migrate");
        assertThat(validateScript)
                .contains("local-env.ps1")
                .contains(".\\mvnw.cmd flyway:validate");
    }

    @Test
    void localPipelineStartsRootComposePostgresAndRunsFlywayBeforeTests() throws IOException {
        String localEnvScript = Files.readString(Path.of("scripts/local-env.ps1"));
        String localUpScript = Files.readString(Path.of("scripts/local-up.ps1"));
        String fullLocalCheck = Files.readString(Path.of("scripts/full-local-check.ps1"));

        assertThat(localEnvScript)
                .contains("Start-LocalPostgresAndRedis")
                .contains("Start-LocalContainerOrComposeService")
                .contains("docker compose up -d $ServiceName")
                .contains("Assert-LastCommandSucceeded");
        assertThat(localUpScript)
                .contains("Start-LocalPostgresAndRedis")
                .doesNotContain("docker/docker-compose.local.yml");
        assertThat(fullLocalCheck)
                .contains("Start-LocalPostgresAndRedis")
                .contains(".\\mvnw.cmd flyway:migrate")
                .contains(".\\mvnw.cmd flyway:validate")
                .contains(".\\mvnw.cmd test")
                .contains(".\\mvnw.cmd verify")
                .doesNotContain("docker/docker-compose.local.yml");
    }

    @Test
    void readmeDocumentsLocalMigrationVerification() throws IOException {
        String readme = Files.readString(Path.of("README.md"));

        assertThat(readme)
                .contains("Local Migration Verification")
                .contains(".\\scripts\\local-up.ps1")
                .contains(".\\scripts\\flyway-migrate.ps1")
                .contains(".\\scripts\\flyway-validate.ps1")
                .contains(".\\scripts\\full-local-check.ps1");
    }
}
