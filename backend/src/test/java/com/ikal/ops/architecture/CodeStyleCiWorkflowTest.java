package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class CodeStyleCiWorkflowTest {
    private static final Path WORKFLOW = Path.of(".github", "workflows", "code-style.yml");
    private static final Path POM = Path.of("pom.xml");

    @Test
    void workflowDetectsOnlyMavenSelectedStyleTools() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("<artifactId>maven-checkstyle-plugin</artifactId>")
                .contains("<artifactId>spotless-maven-plugin</artifactId>")
                .contains("echo \"name=none\" >> \"$GITHUB_OUTPUT\"")
                .contains("steps.style-tool.outputs.name == 'checkstyle'")
                .contains("steps.style-tool.outputs.name == 'spotless'")
                .contains("steps.style-tool.outputs.name == 'none'");
    }

    @Test
    void workflowPerformsChecksAndNeverReformatsCiWorkingTree() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("./mvnw -B -ntp checkstyle:check")
                .contains("./mvnw -B -ntp spotless:check")
                .doesNotContain("spotless:apply")
                .doesNotContain("format:apply");
    }

    @Test
    void unselectedStylePolicyRemainsAnExplicitSuccessfulNoOp() throws Exception {
        String pom = Files.readString(POM, StandardCharsets.UTF_8);
        String workflow = workflow();

        boolean checkstyleSelected = pom.contains("<artifactId>maven-checkstyle-plugin</artifactId>");
        boolean spotlessSelected = pom.contains("<artifactId>spotless-maven-plugin</artifactId>");

        assertThat(checkstyleSelected || spotlessSelected).isFalse();
        assertThat(workflow).contains("No formatter or Checkstyle ruleset is selected in pom.xml.");
    }

    @Test
    void workflowUsesPinnedToolchainLeastPrivilegeAndBoundedExecution() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("actions/checkout@v4")
                .contains("actions/setup-java@v4")
                .contains("java-version: \"21\"")
                .contains("cache: maven")
                .contains("contents: read")
                .contains("timeout-minutes: 10")
                .contains("cancel-in-progress: true");
    }

    private static String workflow() throws Exception {
        return Files.readString(WORKFLOW, StandardCharsets.UTF_8);
    }
}
