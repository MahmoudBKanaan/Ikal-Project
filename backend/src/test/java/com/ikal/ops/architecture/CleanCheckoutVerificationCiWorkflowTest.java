package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class CleanCheckoutVerificationCiWorkflowTest {
    private static final Path WORKFLOW =
            Path.of(".github", "workflows", "clean-checkout-verification.yml");

    @Test
    void workflowRequiresAStatelessCleanCheckoutBeforeBuild() throws Exception {
        String workflow = workflow();
        int checkout = workflow.indexOf("actions/checkout@v4");
        int cleanlinessCheck = workflow.indexOf("git status --porcelain --untracked-files=all");
        int verify = workflow.indexOf("./mvnw -B -ntp clean verify");

        assertThat(workflow)
                .contains("clean: true")
                .contains("fetch-depth: 1");
        assertThat(checkout).isGreaterThanOrEqualTo(0);
        assertThat(cleanlinessCheck).isGreaterThan(checkout);
        assertThat(verify).isGreaterThan(cleanlinessCheck);
    }

    @Test
    void workflowRunsUnitAndIntegrationTestsThroughCleanVerify() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("./mvnw -B -ntp clean verify -Dspring.profiles.active=test")
                .doesNotContain("-DskipTests")
                .doesNotContain("-Dmaven.test.skip=true")
                .doesNotContain("continue-on-error: true");
    }

    @Test
    void workflowProvidesHealthyUtf8PostgresAndRedisDependencies() throws Exception {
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
    void workflowAlwaysRetainsBothMavenTestReportFamilies() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("if: always()")
                .contains("target/surefire-reports/")
                .contains("target/failsafe-reports/")
                .contains("if-no-files-found: warn");
    }

    @Test
    void workflowUsesLeastPrivilegePinnedJavaAndBoundedExecution() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("contents: read")
                .contains("actions/setup-java@v4")
                .contains("java-version: \"21\"")
                .contains("cache: maven")
                .contains("timeout-minutes: 40")
                .contains("cancel-in-progress: true");
    }

    private static String workflow() throws Exception {
        return Files.readString(WORKFLOW, StandardCharsets.UTF_8);
    }
}
