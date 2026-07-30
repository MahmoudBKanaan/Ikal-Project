package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class FlywayValidationCiWorkflowTest {
    private static final Path WORKFLOW =
            Path.of(".github", "workflows", "flyway-validation.yml");

    @Test
    void workflowMigratesBeforeValidatingRepositoryMigrations() throws Exception {
        String workflow = workflow();
        int migrate = workflow.indexOf("flyway:migrate");
        int validate = workflow.indexOf("flyway:validate");

        assertThat(workflow)
                .contains("-Dflyway.locations=filesystem:src/main/resources/db/migration");
        assertThat(migrate).isGreaterThanOrEqualTo(0);
        assertThat(validate).isGreaterThan(migrate);
    }

    @Test
    void workflowUsesIsolatedHealthyUtf8PostgresDatabase() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("image: postgres:16")
                .contains("POSTGRES_DB: ikal_flyway_validation")
                .contains("POSTGRES_INITDB_ARGS: \"--encoding=UTF8 --locale=C.UTF-8\"")
                .contains("pg_isready -U ikal -d ikal_flyway_validation")
                .contains("FLYWAY_URL: jdbc:postgresql://localhost:5432/ikal_flyway_validation")
                .doesNotContain("redis:");
    }

    @Test
    void workflowUsesPinnedToolchainMavenWrapperAndLeastPrivilege() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("actions/checkout@v4")
                .contains("actions/setup-java@v4")
                .contains("distribution: temurin")
                .contains("java-version: \"21\"")
                .contains("cache: maven")
                .contains("chmod +x ./mvnw")
                .contains("./mvnw -B -ntp")
                .contains("contents: read")
                .contains("timeout-minutes: 15");
    }

    @Test
    void workflowSupportsPullRequestsPushesAndSafeCancellation() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("workflow_dispatch:")
                .contains("push:")
                .contains("pull_request:")
                .contains("group: flyway-validation-${{ github.ref }}")
                .contains("cancel-in-progress: true");
    }

    private static String workflow() throws Exception {
        return Files.readString(WORKFLOW, StandardCharsets.UTF_8);
    }
}
