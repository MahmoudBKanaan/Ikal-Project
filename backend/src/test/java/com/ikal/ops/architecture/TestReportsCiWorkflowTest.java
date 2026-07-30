package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class TestReportsCiWorkflowTest {
    private static final Path WORKFLOW = Path.of(".github", "workflows", "test-reports.yml");
    private static final Path UNIT_WORKFLOW = Path.of(".github", "workflows", "unit-tests.yml");
    private static final Path INTEGRATION_WORKFLOW =
            Path.of(".github", "workflows", "integration-tests.yml");

    @Test
    void reportingRunsAfterBothTestWorkflowsComplete() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("workflow_run:")
                .contains("- Backend Unit Tests")
                .contains("- Backend Integration Tests")
                .contains("- completed")
                .contains("github.event.workflow_run.conclusion != 'cancelled'");
    }

    @Test
    void reporterMapsEachSourceWorkflowToItsJUnitArtifact() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("dorny/test-reporter@v3")
                .contains("'unit-test-reports'")
                .contains("'integration-test-reports'")
                .contains("path: \"**/*.xml\"")
                .contains("reporter: java-junit")
                .contains("fail-on-error: true")
                .contains("fail-on-empty: true");
    }

    @Test
    void sourceWorkflowsAlwaysRetainExpectedReportArtifacts() throws Exception {
        String unit = Files.readString(UNIT_WORKFLOW, StandardCharsets.UTF_8);
        String integration = Files.readString(INTEGRATION_WORKFLOW, StandardCharsets.UTF_8);

        assertThat(unit)
                .contains("if: always()")
                .contains("name: unit-test-reports")
                .contains("path: target/surefire-reports/");
        assertThat(integration)
                .contains("if: always()")
                .contains("name: integration-test-reports")
                .contains("path: target/failsafe-reports/");
    }

    @Test
    void reporterHasOnlyPermissionsNeededToReadArtifactsAndWriteChecks() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("actions: read")
                .contains("checks: write")
                .contains("contents: read")
                .contains("timeout-minutes: 10")
                .doesNotContain("actions/checkout")
                .doesNotContain("\n        run:", "\n      - run:");
    }

    private static String workflow() throws Exception {
        return Files.readString(WORKFLOW, StandardCharsets.UTF_8);
    }
}
