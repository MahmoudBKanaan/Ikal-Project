package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards that the Maven Wrapper is self-contained enough for a clean environment
 * (fresh clone / CI runner) without a preinstalled system Maven distribution.
 *
 * <p>These tests validate configuration and repository layout only; they do not invoke Maven.
 */
@Tag("unit")
class MavenWrapperCleanEnvironmentTest {

    private static final Path MVNW = Path.of("mvnw");
    private static final Path MVNW_CMD = Path.of("mvnw.cmd");
    private static final Path WRAPPER_DIR = Path.of(".mvn", "wrapper");
    private static final Path WRAPPER_PROPERTIES = WRAPPER_DIR.resolve("maven-wrapper.properties");
    private static final Path WRAPPER_JAR = WRAPPER_DIR.resolve("maven-wrapper.jar");
    private static final Path GITIGNORE = Path.of(".gitignore");
    private static final Path BACKEND_CI = Path.of(".github", "workflows", "backend-ci.yml");
    private static final Path README = Path.of("README.md");

    @Test
    void should_includeSelfContainedWrapperArtifactsForCleanCheckout() throws IOException {
        assertThat(MVNW).as("Unix wrapper script").exists().isRegularFile();
        assertThat(MVNW_CMD).as("Windows wrapper script").exists().isRegularFile();
        assertThat(WRAPPER_PROPERTIES).as("wrapper properties").exists().isRegularFile();
        assertThat(WRAPPER_JAR)
                .as("maven-wrapper.jar must be present so clean clones can bootstrap without system Maven")
                .exists()
                .isRegularFile();
        assertThat(Files.size(WRAPPER_JAR))
                .as("maven-wrapper.jar must not be empty")
                .isGreaterThan(1_000L);

        String shebang = Files.readAllLines(MVNW, StandardCharsets.UTF_8).getFirst();
        assertThat(shebang).startsWith("#!");
    }

    @Test
    void should_pinHttpsMavenCentralDistributionAndWrapperUrls() throws IOException {
        String properties = Files.readString(WRAPPER_PROPERTIES, StandardCharsets.UTF_8);

        assertThat(properties)
                .contains("distributionUrl=")
                .contains("wrapperUrl=");

        String distributionUrl = propertyValue(properties, "distributionUrl");
        String wrapperUrl = propertyValue(properties, "wrapperUrl");

        assertThat(distributionUrl)
                .as("distributionUrl must be HTTPS Maven Central (or compatible) for clean downloads")
                .startsWith("https://")
                .contains("repo.maven.apache.org/maven2/")
                .contains("apache-maven-")
                .endsWith("-bin.zip");

        assertThat(wrapperUrl)
                .as("wrapperUrl must be HTTPS Maven Central for clean wrapper jar recovery")
                .startsWith("https://")
                .contains("repo.maven.apache.org/maven2/")
                .contains("maven-wrapper")
                .endsWith(".jar");
    }

    @Test
    void should_notRequirePreinstalledSystemMavenInCiOrLocalScripts() throws IOException {
        String workflow = Files.readString(BACKEND_CI, StandardCharsets.UTF_8);

        assertThat(workflow)
                .as("CI clean runners must bootstrap via the committed Maven Wrapper")
                .contains("chmod +x ./mvnw")
                .contains("./mvnw -version")
                .contains("./mvnw -B compile")
                .contains("./mvnw -B test")
                .contains("./mvnw -B clean verify")
                .contains("./mvnw -B package");

        assertThat(workflow)
                .as("CI must not depend on a preinstalled system mvn binary")
                .doesNotContain("mvn -B")
                .doesNotContain("sudo apt-get install maven")
                .doesNotContain("actions/setup-maven");

        try (Stream<Path> scripts = Files.list(Path.of("scripts"))) {
            List<Path> powershellScripts = scripts
                    .filter(path -> path.getFileName().toString().endsWith(".ps1"))
                    .toList();

            assertThat(powershellScripts).isNotEmpty();
            for (Path script : powershellScripts) {
                String content = Files.readString(script, StandardCharsets.UTF_8);
                assertThat(content)
                        .as("Local script %s must not invoke a bare system 'mvn' binary", script.getFileName())
                        .doesNotContain(" mvn ")
                        .doesNotContain("\tmvn ")
                        .doesNotContain("\nmvn ");

                if (content.contains("mvnw") || content.contains("Maven") || content.contains("flyway:")) {
                    assertThat(content)
                            .as("Maven-related script %s must use the Windows wrapper", script.getFileName())
                            .contains("mvnw.cmd");
                }
            }
        }
    }

    @Test
    void should_allowMavenWrapperJarDespiteGenericJarIgnore() throws IOException {
        String gitignore = Files.readString(GITIGNORE, StandardCharsets.UTF_8);
        List<String> rules = gitignore.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        assertThat(rules)
                .as("Generic *.jar ignore must remain for build artifacts")
                .anyMatch(rule -> rule.equals("*.jar"));

        assertThat(rules)
                .as("maven-wrapper.jar must be explicitly un-ignored for clean-environment delivery")
                .anyMatch(rule -> rule.equals("!.mvn/wrapper/maven-wrapper.jar")
                        || rule.equals("!/.mvn/wrapper/maven-wrapper.jar"));
    }

    @Test
    void should_documentWrapperUsageForLocalCleanEnvironment() throws IOException {
        String readme = Files.readString(README, StandardCharsets.UTF_8);

        assertThat(readme)
                .as("README must document Maven Wrapper usage for developers without system Maven")
                .contains("mvnw");
    }

    @Test
    void should_resolveWrapperJarRelativeToProjectBaseDirectory() throws IOException {
        String unixScript = Files.readString(MVNW, StandardCharsets.UTF_8);
        String windowsScript = Files.readString(MVNW_CMD, StandardCharsets.UTF_8);

        assertThat(unixScript)
                .as("Unix wrapper must locate the jar under the project .mvn/wrapper directory")
                .contains(".mvn/wrapper/maven-wrapper.jar")
                .contains("MAVEN_PROJECTBASEDIR");

        assertThat(windowsScript)
                .as("Windows wrapper must locate the jar under the project .mvn/wrapper directory")
                .contains(".mvn\\wrapper\\maven-wrapper.jar")
                .contains("MAVEN_PROJECTBASEDIR");
    }

    private static String propertyValue(String propertiesContent, String key) {
        String prefix = key + "=";
        return propertiesContent.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .filter(line -> line.startsWith(prefix))
                .map(line -> line.substring(prefix.length()).trim())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing property: " + key));
    }
}
