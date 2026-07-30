package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class BackendCiWorkflowTest {

    private static final Path WORKFLOW = Path.of(".github/workflows/backend-ci.yml");

    @Test
    void backendCiRunsPostgresBackedFlywayMigrationAndValidation() throws IOException {
        String workflow = Files.readString(WORKFLOW);

        assertThat(WORKFLOW).exists().isRegularFile();
        assertThat(workflow)
                .contains("postgres:")
                .contains("image: postgres:16")
                .contains("POSTGRES_DB: ikal_ops")
                .contains("POSTGRES_USER: ikal")
                .contains("POSTGRES_PASSWORD: ikal_dev_password")
                .contains("TEST_DB_URL: jdbc:postgresql://localhost:5432/ikal_ops")
                .contains("Run Flyway migrate and validate")
                .contains("org.flywaydb:flyway-maven-plugin:migrate")
                .contains("org.flywaydb:flyway-maven-plugin:validate")
                .contains("-Dflyway.url=jdbc:postgresql://localhost:5432/ikal_ops")
                .contains("-Dflyway.locations=filesystem:src/main/resources/db/migration");
    }

    @Test
    void backendCiRunsJava21MavenVerifyWithoutSkippingTests() throws IOException {
        String workflow = Files.readString(WORKFLOW);

        assertThat(workflow)
                .contains("actions/setup-java@v4")
                .contains("java-version: \"21\"")
                .contains("cache: maven")
                .contains("Run unit tests")
                .contains("./mvnw -B test -Dspring.profiles.active=test")
                .contains("Run Maven clean verify with integration tests")
                .contains("./mvnw -B clean verify -Dspring.profiles.active=test");

        assertThat(workflow)
                .doesNotContain("-DskipTests")
                .doesNotContain("-Dmaven.test.skip=true")
                .doesNotContain("skipTests: true");
    }

    @Test
    void backendCiKeepsExpectedTriggersAndNoProductionDeployment() throws IOException {
        String workflow = Files.readString(WORKFLOW);

        assertThat(workflow)
                .contains("workflow_dispatch:")
                .contains("pull_request:")
                .contains("- main")
                .contains("- develop")
                .contains("concurrency:")
                .contains("cancel-in-progress: true");

        assertThat(workflow.toLowerCase())
                .doesNotContain("production deploy")
                .doesNotContain("aws-actions/configure-aws-credentials");
    }

    @Test
    void backendCiVerifiesMavenWrapperInCleanRunnerBeforeBuild() throws IOException {
        String workflow = Files.readString(WORKFLOW);

        assertThat(workflow)
                .as("Clean CI runners must make mvnw executable and prove the wrapper works before builds")
                .contains("Make Maven Wrapper executable")
                .contains("chmod +x ./mvnw")
                .contains("Show Maven and Java versions")
                .contains("./mvnw -version");

        int chmodIndex = workflow.indexOf("chmod +x ./mvnw");
        int versionIndex = workflow.indexOf("./mvnw -version");
        int compileIndex = workflow.indexOf("./mvnw -B compile");

        assertThat(chmodIndex).isGreaterThanOrEqualTo(0);
        assertThat(versionIndex).isGreaterThan(chmodIndex);
        assertThat(compileIndex).isGreaterThan(versionIndex);
    }
}
