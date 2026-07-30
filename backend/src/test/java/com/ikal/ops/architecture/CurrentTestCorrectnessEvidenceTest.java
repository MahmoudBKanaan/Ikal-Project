package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class CurrentTestCorrectnessEvidenceTest {
    private static final Path UNIT_WORKFLOW = Path.of(".github", "workflows", "unit-tests.yml");
    private static final Path INTEGRATION_WORKFLOW =
            Path.of(".github", "workflows", "integration-tests.yml");
    private static final Path CLEAN_WORKFLOW =
            Path.of(".github", "workflows", "clean-checkout-verification.yml");
    private static final Path REPORT_WORKFLOW =
            Path.of(".github", "workflows", "test-reports.yml");
    private static final Path POLICY = Path.of("docs", "testing", "TEST_CORRECTNESS.md");

    @Test
    void cleanVerifyExecutionIsTheAuthoritativeCurrentCorrectnessSignal() throws Exception {
        String workflow = read(CLEAN_WORKFLOW);

        assertThat(workflow)
                .contains("clean: true")
                .contains("git status --porcelain --untracked-files=all")
                .contains("./mvnw -B -ntp clean verify -Dspring.profiles.active=test")
                .doesNotContain("-DskipTests", "continue-on-error: true");
    }

    @Test
    void reportArtifactsAreProducedOnlyAfterTheirTestCommands() throws Exception {
        assertCommandPrecedesReport(
                read(UNIT_WORKFLOW),
                "./mvnw -B -ntp test -Dspring.profiles.active=test",
                "path: target/surefire-reports/");
        assertCommandPrecedesReport(
                read(INTEGRATION_WORKFLOW),
                "failsafe:integration-test failsafe:verify",
                "path: target/failsafe-reports/");
        assertCommandPrecedesReport(
                read(CLEAN_WORKFLOW),
                "./mvnw -B -ntp clean verify -Dspring.profiles.active=test",
                "target/surefire-reports/");
    }

    @Test
    void reportPublishingConsumesCiArtifactsRatherThanLocalWorkspaceHistory() throws Exception {
        String workflow = read(REPORT_WORKFLOW);

        assertThat(workflow)
                .contains("workflow_run:")
                .contains("artifact:")
                .contains("'unit-test-reports'")
                .contains("'integration-test-reports'")
                .doesNotContain("actions/checkout");
    }

    @Test
    void generatedTestReportsRemainIgnoredBuildOutput() throws Exception {
        String gitignore = read(Path.of(".gitignore"));
        String repositoryRules = read(Path.of("docs", "architecture", "REPOSITORY_RULES.md"));

        assertThat(gitignore.lines().map(String::trim).toList()).contains("target/");
        assertThat(repositoryRules)
                .contains("target/surefire-reports/")
                .contains("target/failsafe-reports/");
    }

    @Test
    void policyForbidsInferringGreenStatusWhenTestsWereNotRun() throws Exception {
        String policy = read(POLICY);

        assertThat(policy)
                .contains("not proof that the current source tree is correct")
                .contains("Uploaded reports help diagnose that run; they do not replace its exit status")
                .contains("describe them as **not run**")
                .contains("Do not infer a green result from an existing `target` directory");
    }

    private static void assertCommandPrecedesReport(String workflow, String command, String report) {
        int commandIndex = workflow.indexOf(command);
        int reportIndex = workflow.indexOf(report);

        assertThat(commandIndex).as("test command %s", command).isGreaterThanOrEqualTo(0);
        assertThat(reportIndex).as("report path %s", report).isGreaterThan(commandIndex);
    }

    private static String read(Path path) throws Exception {
        return Files.readString(path, StandardCharsets.UTF_8);
    }
}
