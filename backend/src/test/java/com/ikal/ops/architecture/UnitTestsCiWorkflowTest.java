package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class UnitTestsCiWorkflowTest {
    private static final Path WORKFLOW = Path.of(".github", "workflows", "unit-tests.yml");

    @Test
    void unitTestWorkflowUsesPinnedJavaAndMavenWrapperWithDependencyCaching() throws Exception {
        String workflow = Files.readString(WORKFLOW, StandardCharsets.UTF_8);

        assertThat(workflow)
                .contains("actions/checkout@v4")
                .contains("actions/setup-java@v4")
                .contains("distribution: temurin")
                .contains("java-version: \"21\"")
                .contains("cache: maven")
                .contains("chmod +x ./mvnw")
                .contains("./mvnw -B -ntp test -Dspring.profiles.active=test");
    }

    @Test
    void unitTestWorkflowRunsOnChangesAndManualDispatchWithLeastPrivilege() throws Exception {
        String workflow = Files.readString(WORKFLOW, StandardCharsets.UTF_8);

        assertThat(workflow)
                .contains("workflow_dispatch:")
                .contains("push:")
                .contains("pull_request:")
                .contains("permissions:")
                .contains("contents: read")
                .contains("timeout-minutes: 15")
                .contains("cancel-in-progress: true");
    }

    @Test
    void unitTestWorkflowDoesNotStartInfrastructureOrInvokeIntegrationLifecycle() throws Exception {
        String workflow = Files.readString(WORKFLOW, StandardCharsets.UTF_8);

        assertThat(workflow)
                .doesNotContain("services:")
                .doesNotContain("postgres:")
                .doesNotContain("redis:")
                .doesNotContain("mvnw -B verify")
                .doesNotContain("mvnw -B integration-test")
                .doesNotContain("docker compose");
    }

    @Test
    void unitTestReportsAreRetainedEvenWhenTestsFail() throws Exception {
        String workflow = Files.readString(WORKFLOW, StandardCharsets.UTF_8);

        assertThat(workflow)
                .contains("if: always()")
                .contains("actions/upload-artifact@v4")
                .contains("path: target/surefire-reports/")
                .contains("if-no-files-found: warn");
    }
}
