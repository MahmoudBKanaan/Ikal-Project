package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Repository hygiene guards for SKB delivery rules.
 *
 * <p>Generated Maven {@code target/} output, local env/secret files, logs, and Docker/PostgreSQL
 * runtime data under {@code docker/.data/} must never be part of the delivered codebase or Git history.
 * The Unix Maven wrapper script {@code mvnw} must remain executable for Linux/macOS CI and local use.
 */
@Tag("unit")
class RepositoryHygieneTest {

    private static final Path GITIGNORE = Path.of(".gitignore");
    private static final Path MODULE_ROOT = Path.of("").toAbsolutePath().normalize();
    private static final Path DOCKER_DATA = Path.of("docker", ".data");
    private static final Path ENV_EXAMPLE = Path.of(".env.example");
    private static final Path MVNW = Path.of("mvnw");
    private static final Path MVNW_CMD = Path.of("mvnw.cmd");
    private static final Path MAVEN_WRAPPER_PROPERTIES = Path.of(".mvn", "wrapper", "maven-wrapper.properties");
    private static final Path MAVEN_WRAPPER_JAR = Path.of(".mvn", "wrapper", "maven-wrapper.jar");

    @Test
    void should_fail_when_targetDirectoryCommitted() throws Exception {
        assertThat(GITIGNORE)
                .as(".gitignore must exist so generated Maven output stays out of the repository")
                .exists()
                .isRegularFile();

        List<String> ignoreRules = readGitignoreRules();

        assertThat(ignoreRules)
                .as(".gitignore must exclude Maven target/ build output (repository rule R-001)")
                .anyMatch(RepositoryHygieneTest::isTargetIgnoreRule);

        List<String> trackedTargetFiles = listTrackedGitFiles().stream()
                .filter(RepositoryHygieneTest::isMavenTargetPath)
                .toList();

        assertThat(trackedTargetFiles)
                .as("Generated Maven target/ output must never be committed to the repository (R-001)")
                .isEmpty();

        Path repositoryRules = Path.of("docs", "architecture", "REPOSITORY_RULES.md");
        assertThat(repositoryRules)
                .as("Repository rule R-001 must be documented for generated build output")
                .exists()
                .isRegularFile();
        assertThat(Files.readString(repositoryRules, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT))
                .contains("generated build output must never be committed");
    }

    @Test
    void should_fail_when_dockerDataCommitted() throws Exception {
        assertThat(GITIGNORE)
                .as(".gitignore must exist so local Docker/PostgreSQL data stays out of the repository")
                .exists()
                .isRegularFile();

        List<String> ignoreRules = readGitignoreRules();

        assertThat(ignoreRules)
                .as(".gitignore must exclude docker/.data/ PostgreSQL runtime data (repository rule R-002)")
                .anyMatch(RepositoryHygieneTest::isDockerDataIgnoreRule);

        List<String> trackedDockerDataFiles = listTrackedGitFiles().stream()
                .filter(RepositoryHygieneTest::isDockerDataPath)
                .toList();

        assertThat(trackedDockerDataFiles)
                .as("Local docker/.data/ PostgreSQL runtime data must never be committed to the repository (R-002)")
                .isEmpty();

        // Delivery hygiene: if the directory exists on disk it is local-only runtime state,
        // never a source artifact. Prefer absence in a clean delivery tree when possible.
        if (Files.exists(DOCKER_DATA)) {
            assertThat(Files.isDirectory(DOCKER_DATA))
                    .as("docker/.data must be a local runtime directory when present, not a tracked source file")
                    .isTrue();
        }

        Path repositoryRules = Path.of("docs", "architecture", "REPOSITORY_RULES.md");
        assertThat(repositoryRules)
                .as("Repository rule R-002 must be documented for local PostgreSQL data")
                .exists()
                .isRegularFile();
        assertThat(Files.readString(repositoryRules, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT))
                .contains("local postgresql data must never be committed");
    }

    @Test
    void should_verifyGitignoreContainsTargetEnvLogsSecretsDockerData() throws Exception {
        assertThat(GITIGNORE)
                .as(".gitignore is required by SKB repository standards")
                .exists()
                .isRegularFile();

        List<String> ignoreRules = readGitignoreRules();

        assertThat(ignoreRules)
                .as(".gitignore must continue to exclude Maven target/ output")
                .anyMatch(RepositoryHygieneTest::isTargetIgnoreRule);

        assertThat(ignoreRules)
                .as(".gitignore must continue to exclude .env")
                .anyMatch(rule -> normalizeRule(rule).equals(".env"));

        assertThat(ignoreRules)
                .as(".gitignore must continue to exclude .env.* variants")
                .anyMatch(rule -> normalizeRule(rule).equals(".env.*"));

        assertThat(ignoreRules)
                .as(".gitignore must keep .env.example as an allowed template exception")
                .anyMatch(rule -> normalizeRule(rule).equals("!.env.example"));

        assertThat(ignoreRules)
                .as(".gitignore must continue to exclude log files and/or log directories")
                .anyMatch(RepositoryHygieneTest::isLogIgnoreRule);

        assertThat(ignoreRules)
                .as(".gitignore must continue to exclude secret material patterns")
                .anyMatch(RepositoryHygieneTest::isSecretIgnoreRule);

        assertThat(ignoreRules)
                .as(".gitignore must continue to exclude docker/.data/ runtime data")
                .anyMatch(RepositoryHygieneTest::isDockerDataIgnoreRule);

        assertThat(ENV_EXAMPLE)
                .as(".env.example must remain available as the non-secret local template")
                .exists()
                .isRegularFile();
    }

    @Test
    void should_fail_when_envOrSecretFilesCommitted() throws Exception {
        List<String> trackedForbidden = listTrackedGitFiles().stream()
                .filter(RepositoryHygieneTest::isEnvOrSecretPath)
                .toList();

        assertThat(trackedForbidden)
                .as("Env files, logs, secret material, and docker/.data must never be committed")
                .isEmpty();
    }

    @Test
    void should_verifyMavenWrapperFilesExist() throws Exception {
        assertThat(MVNW)
                .as("Unix Maven wrapper script mvnw must exist")
                .exists()
                .isRegularFile();
        assertThat(MVNW_CMD)
                .as("Windows Maven wrapper script mvnw.cmd must exist")
                .exists()
                .isRegularFile();
        assertThat(MAVEN_WRAPPER_PROPERTIES)
                .as("Maven wrapper properties must exist under .mvn/wrapper/")
                .exists()
                .isRegularFile();
        assertThat(MAVEN_WRAPPER_JAR)
                .as("maven-wrapper.jar must exist for clean-environment bootstrap without system Maven")
                .exists()
                .isRegularFile();

        String wrapperProperties = Files.readString(MAVEN_WRAPPER_PROPERTIES, StandardCharsets.UTF_8);
        assertThat(wrapperProperties)
                .as("Maven wrapper properties must define a distribution URL")
                .contains("distributionUrl=")
                .contains("wrapperUrl=");

        String shebangLine = Files.readAllLines(MVNW, StandardCharsets.UTF_8).stream()
                .findFirst()
                .orElse("");
        assertThat(shebangLine)
                .as("mvnw must start with a Unix shell shebang for executable use")
                .startsWith("#!");
    }

    @Test
    void should_verifyMvnwIsExecutableOnUnixLikeSystems() throws Exception {
        assertThat(MVNW)
                .as("mvnw must exist before executable-bit verification")
                .exists()
                .isRegularFile();

        // POSIX filesystems: executable bit should be present for local ./mvnw invocation.
        // Windows may not surface Unix mode bits on the working tree; Git mode is authoritative for delivery.
        if (!isWindowsOs()) {
            assertThat(Files.isExecutable(MVNW))
                    .as("mvnw must be executable on Unix-like filesystems")
                    .isTrue();
        }

        String gitMode = gitFileModeForModulePath("mvnw");
        assertThat(gitMode)
                .as("Git must track mvnw so Unix executable mode can be verified for Linux/macOS clones and CI")
                .isNotBlank();
        assertThat(gitMode)
                .as("Git must store mvnw with the Unix executable mode (100755) for Linux/macOS clones and CI")
                .isEqualTo("100755");
    }

    private static boolean isWindowsOs() {
        String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return osName.contains("win");
    }

    /**
     * Returns the Git index/object mode for a path relative to this module root (e.g. {@code mvnw}),
     * or {@code null} when Git is unavailable.
     */
    private static String gitFileModeForModulePath(String relativePath)
            throws IOException, InterruptedException {
        Path gitRoot = resolveGitRoot();
        if (gitRoot == null) {
            return null;
        }

        String moduleRelative = MODULE_ROOT.getFileName().resolve(relativePath).toString().replace('\\', '/');
        String moduleRootRelative = relativePath.replace('\\', '/');

        ProcessBuilder builder = new ProcessBuilder(
                "git", "-c", "safe.directory=*", "-C", gitRoot.toString(),
                "ls-files", "-s", "--", moduleRelative, moduleRootRelative);
        builder.redirectErrorStream(true);
        Process process = builder.start();
        boolean finished = process.waitFor(15, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("git ls-files -s timed out while checking mvnw executable mode");
        }

        String output;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines().collect(Collectors.joining("\n")).trim();
        }

        if (process.exitValue() != 0 || output.isBlank()) {
            return null;
        }

        // Format: <mode> <object> <stage>\t<path>
        String firstLine = output.lines().findFirst().orElse("").trim();
        if (firstLine.isEmpty()) {
            return null;
        }
        String[] parts = firstLine.split("\\s+");
        return parts.length > 0 ? parts[0] : null;
    }

    private static List<String> readGitignoreRules() throws IOException {
        String gitignore = Files.readString(GITIGNORE, StandardCharsets.UTF_8);
        return gitignore.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();
    }

    private static String normalizeRule(String rule) {
        return rule.replace('\\', '/').trim();
    }

    private static boolean isTargetIgnoreRule(String rule) {
        String normalized = normalizeRule(rule);
        return normalized.equals("target/")
                || normalized.equals("target")
                || normalized.equals("/target/")
                || normalized.equals("/target")
                || normalized.equals("**/target/")
                || normalized.equals("**/target");
    }

    private static boolean isDockerDataIgnoreRule(String rule) {
        String normalized = normalizeRule(rule);
        return normalized.equals("docker/.data/")
                || normalized.equals("docker/.data")
                || normalized.equals("/docker/.data/")
                || normalized.equals("/docker/.data")
                || normalized.equals("**/docker/.data/")
                || normalized.equals("**/docker/.data");
    }

    private static boolean isLogIgnoreRule(String rule) {
        String normalized = normalizeRule(rule);
        return normalized.equals("*.log")
                || normalized.equals("logs/")
                || normalized.equals("logs")
                || normalized.equals("/logs/")
                || normalized.equals("**/logs/");
    }

    private static boolean isSecretIgnoreRule(String rule) {
        String normalized = normalizeRule(rule);
        return normalized.equals("*.pem")
                || normalized.equals("*.key")
                || normalized.equals("*.crt")
                || normalized.equals("*.p12")
                || normalized.equals("*.jks")
                || normalized.equals("*.secret")
                || normalized.equals("secrets/")
                || normalized.equals("secrets");
    }

    /**
     * Detects tracked env, secret, log, or docker data paths that must never be committed.
     * Allows the non-secret {@code .env.example} template.
     */
    private static boolean isEnvOrSecretPath(String gitPath) {
        String path = gitPath.replace('\\', '/');
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        String lowerName = fileName.toLowerCase(Locale.ROOT);

        if (fileName.equals(".env.example") || path.endsWith("/.env.example")) {
            return false;
        }

        if (fileName.equals(".env")
                || fileName.startsWith(".env.")
                || path.endsWith("/.env")
                || path.contains("/.env.")) {
            return true;
        }

        if (path.equals("logs")
                || path.startsWith("logs/")
                || path.endsWith("/logs")
                || path.contains("/logs/")
                || lowerName.endsWith(".log")) {
            return true;
        }

        if (lowerName.endsWith(".pem")
                || lowerName.endsWith(".key")
                || lowerName.endsWith(".crt")
                || lowerName.endsWith(".p12")
                || lowerName.endsWith(".jks")
                || lowerName.endsWith(".secret")
                || path.equals("secrets")
                || path.startsWith("secrets/")
                || path.contains("/secrets/")) {
            return true;
        }

        return isDockerDataPath(path);
    }

    /**
     * Detects tracked paths under local Docker PostgreSQL data ({@code docker/.data/}).
     */
    private static boolean isDockerDataPath(String gitPath) {
        String path = gitPath.replace('\\', '/');
        String moduleName = MODULE_ROOT.getFileName().toString();

        if (path.equals("docker/.data") || path.startsWith("docker/.data/")) {
            return true;
        }

        String modulePrefixed = moduleName + "/docker/.data";
        return path.equals(modulePrefixed) || path.startsWith(modulePrefixed + "/");
    }

    /**
     * Detects tracked paths that belong to a Maven {@code target/} build tree for this module
     * (or any nested module path segment named {@code target} followed by Maven output dirs).
     */
    private static boolean isMavenTargetPath(String gitPath) {
        String path = gitPath.replace('\\', '/');
        String moduleName = MODULE_ROOT.getFileName().toString();

        if (path.equals("target") || path.startsWith("target/")) {
            return true;
        }

        String modulePrefixed = moduleName + "/target";
        if (path.equals(modulePrefixed) || path.startsWith(modulePrefixed + "/")) {
            return true;
        }

        int targetIndex = path.indexOf("/target/");
        if (targetIndex < 0) {
            return path.endsWith("/target");
        }

        String afterTarget = path.substring(targetIndex + "/target/".length()).toLowerCase(Locale.ROOT);
        return afterTarget.isEmpty()
                || afterTarget.startsWith("classes")
                || afterTarget.startsWith("test-classes")
                || afterTarget.startsWith("generated-sources")
                || afterTarget.startsWith("generated-test-sources")
                || afterTarget.startsWith("maven-")
                || afterTarget.startsWith("surefire")
                || afterTarget.startsWith("failsafe")
                || afterTarget.endsWith(".jar")
                || afterTarget.endsWith(".class")
                || afterTarget.endsWith(".lst");
    }

    private static List<String> listTrackedGitFiles() throws IOException, InterruptedException {
        Path gitRoot = resolveGitRoot();
        if (gitRoot == null) {
            // Without Git, commit-state cannot be verified; gitignore assertion remains mandatory.
            return List.of();
        }

        ProcessBuilder builder = new ProcessBuilder(
                "git", "-c", "safe.directory=*", "-C", gitRoot.toString(), "ls-files");
        builder.redirectErrorStream(true);
        Process process = builder.start();
        String output;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines().collect(Collectors.joining("\n"));
        }

        boolean finished = process.waitFor(30, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new IllegalStateException("git ls-files timed out while checking repository hygiene");
        }

        if (process.exitValue() != 0) {
            throw new IllegalStateException("git ls-files failed while checking repository hygiene: " + output);
        }

        // Accept NUL separators as well if a host wrapper rewrites the command output.
        String[] parts = output.split("\0|\r?\n");
        List<String> files = new ArrayList<>();
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                files.add(part.trim());
            }
        }
        return files;
    }

    private static Path resolveGitRoot() throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(
                "git", "-c", "safe.directory=*", "-C", MODULE_ROOT.toString(),
                "rev-parse", "--show-toplevel");
        builder.redirectErrorStream(true);
        Process process = builder.start();
        boolean finished = process.waitFor(15, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return null;
        }

        String output;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            output = reader.lines().collect(Collectors.joining("\n")).trim();
        }

        if (process.exitValue() != 0 || output.isBlank()) {
            return null;
        }
        return Path.of(output).toAbsolutePath().normalize();
    }
}
