package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ContainerImageBuildCiWorkflowTest {
    private static final Path WORKFLOW =
            Path.of(".github", "workflows", "container-image-build.yml");
    private static final Path DOCKERIGNORE = Path.of(".dockerignore");

    @Test
    void workflowPackagesJarAndBuildsDockerfileWithOfficialBuildxActions() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("./mvnw -B -ntp package -DskipTests")
                .contains("docker/setup-buildx-action@v4")
                .contains("docker/build-push-action@v7")
                .contains("context: .")
                .contains("file: ./Dockerfile")
                .contains("cache-from: type=gha")
                .contains("cache-to: type=gha,mode=max");
    }

    @Test
    void workflowLoadsAndInspectsImageButNeverPublishesIt() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("push: false")
                .contains("load: true")
                .contains("docker image inspect \"${IMAGE_TAG}\"")
                .contains(".Config.Entrypoint")
                .contains(".Config.ExposedPorts")
                .doesNotContain("docker/login-action")
                .doesNotContain("packages: write");
    }

    @Test
    void dockerContextContainsOnlyBuildDefinitionAndPackagedJar() throws Exception {
        String dockerignore = Files.readString(DOCKERIGNORE, StandardCharsets.UTF_8);

        assertThat(dockerignore.lines().toList()).containsExactly(
                "*",
                "!Dockerfile",
                "!target/",
                "!target/ikal-ops-backend-*.jar");
    }

    @Test
    void workflowUsesLeastPrivilegePinnedJavaAndBoundedExecution() throws Exception {
        String workflow = workflow();

        assertThat(workflow)
                .contains("contents: read")
                .contains("actions/checkout@v4")
                .contains("actions/setup-java@v4")
                .contains("java-version: \"21\"")
                .contains("timeout-minutes: 20")
                .contains("cancel-in-progress: true");
    }

    private static String workflow() throws Exception {
        return Files.readString(WORKFLOW, StandardCharsets.UTF_8);
    }
}
