package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Verifies documented repository rules required by SKB delivery hygiene.
 */
@Tag("unit")
class RepositoryRulesDocumentationTest {

    private static final Path REPOSITORY_RULES = Path.of("docs", "architecture", "REPOSITORY_RULES.md");
    private static final Path GITIGNORE = Path.of(".gitignore");
    private static final Path README = Path.of("README.md");

    @Test
    void should_documentGeneratedBuildOutputMustNeverBeCommitted() throws IOException {
        assertThat(REPOSITORY_RULES)
                .as("Repository rules document must exist under docs/architecture/")
                .exists()
                .isRegularFile();

        String rules = Files.readString(REPOSITORY_RULES, StandardCharsets.UTF_8);
        String normalized = rules.toLowerCase(Locale.ROOT);

        assertThat(rules)
                .as("Rule identifier for generated build output must be present")
                .contains("R-001");

        assertThat(normalized)
                .as("Repository rules must state that generated build output must never be committed")
                .contains("generated build output must never be committed");

        assertThat(normalized)
                .contains("target/")
                .contains("*.class")
                .contains("never be committed");

        assertThat(rules)
                .as("Rule must call out Maven target/ as forbidden build output")
                .contains("`target/`");

        assertThat(rules)
                .as("Rule must allow the Maven Wrapper jar as the only intentional jar exception")
                .contains(".mvn/wrapper/maven-wrapper.jar")
                .contains("!.mvn/wrapper/maven-wrapper.jar");
    }

    @Test
    void should_enforceGeneratedBuildOutputRuleInGitignore() throws IOException {
        List<String> ignoreRules = Files.readAllLines(GITIGNORE, StandardCharsets.UTF_8).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        assertThat(ignoreRules)
                .as(".gitignore must exclude Maven target/ per R-001")
                .anyMatch(rule -> rule.equals("target/") || rule.equals("target"));

        assertThat(ignoreRules)
                .as(".gitignore must exclude compiled class files per R-001")
                .anyMatch(rule -> rule.equals("*.class"));

        assertThat(ignoreRules)
                .as(".gitignore must exclude generic jar build products per R-001")
                .anyMatch(rule -> rule.equals("*.jar"));

        assertThat(ignoreRules)
                .as(".gitignore must keep the Maven Wrapper jar exception")
                .anyMatch(rule -> rule.equals("!.mvn/wrapper/maven-wrapper.jar"));
    }

    @Test
    void should_documentLocalPostgreSqlDataMustNeverBeCommitted() throws IOException {
        assertThat(REPOSITORY_RULES)
                .as("Repository rules document must exist under docs/architecture/")
                .exists()
                .isRegularFile();

        String rules = Files.readString(REPOSITORY_RULES, StandardCharsets.UTF_8);
        String normalized = rules.toLowerCase(Locale.ROOT);

        assertThat(rules)
                .as("Rule identifier for local PostgreSQL data must be present")
                .contains("R-002");

        assertThat(normalized)
                .as("Repository rules must state that local PostgreSQL data must never be committed")
                .contains("local postgresql data must never be committed");

        assertThat(rules)
                .as("Rule must call out docker/.data/ as forbidden PostgreSQL runtime data")
                .contains("`docker/.data/`")
                .contains("docker/.data/");

        assertThat(normalized)
                .as("Rule must direct schema ownership to Flyway migrations, not volume files")
                .contains("flyway");
    }

    @Test
    void should_enforceLocalPostgreSqlDataRuleInGitignore() throws IOException {
        List<String> ignoreRules = Files.readAllLines(GITIGNORE, StandardCharsets.UTF_8).stream()
                .map(String::trim)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        assertThat(ignoreRules)
                .as(".gitignore must exclude docker/.data/ per R-002")
                .anyMatch(rule -> rule.equals("docker/.data/") || rule.equals("docker/.data"));
    }

    @Test
    void should_referenceRepositoryRulesFromReadme() throws IOException {
        String readme = Files.readString(README, StandardCharsets.UTF_8);

        assertThat(readme)
                .as("README must point contributors at repository hygiene rules")
                .contains("REPOSITORY_RULES.md")
                .contains("Repository Rules");

        assertThat(readme.toLowerCase(Locale.ROOT))
                .as("README must mention generated build output and local PostgreSQL data rules")
                .contains("generated build output must never be committed")
                .contains("local postgresql data must never be committed");
    }
}
