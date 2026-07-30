package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class IntegrationTestsCiWorkflowTest {
    private static final Path WORKFLOW =
            Path.of(".github", "workflows", "integration-tests.yml");

    @Test
    void workflowRunsFailsafeIntegrationLifecycleWithoutSurefireTestPhase() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("./mvnw -B -ntp test-compile")
                .contains("failsafe:integration-test failsafe:verify")
                .contains("-Dspring.profiles.active=test")
                .doesNotContain("./mvnw -B -ntp test -Dspring.profiles.active=test");
    }

    @Test
    void workflowProvidesHealthyUtf8PostgresAndRedisServices() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("image: postgres:16")
                .contains("POSTGRES_INITDB_ARGS: \"--encoding=UTF8 --locale=C.UTF-8\"")
                .contains("pg_isready -U ikal -d ikal_ops")
                .contains("image: redis:7")
                .contains("redis-cli ping")
                .contains("TEST_DB_URL: jdbc:postgresql://localhost:5432/ikal_ops");
    }

    @Test
    void workflowUsesPinnedToolchainLeastPrivilegeAndBoundedExecution() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("actions/checkout@v4")
                .contains("actions/setup-java@v4")
                .contains("distribution: temurin")
                .contains("java-version: \"21\"")
                .contains("cache: maven")
                .contains("contents: read")
                .contains("timeout-minutes: 30")
                .contains("cancel-in-progress: true");
    }

    @Test
    void workflowAlwaysRetainsFailsafeReports() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("if: always()")
                .contains("actions/upload-artifact@v4")
                .contains("path: target/failsafe-reports/")
                .contains("if-no-files-found: warn");
    }

    private static String workflow() throws Exception {
        return Files.readString(WORKFLOW, StandardCharsets.UTF_8);
    }
}
