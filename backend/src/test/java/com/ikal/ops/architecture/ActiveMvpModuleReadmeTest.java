package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: each active MVP module has a module README under docs/modules.
 */
@Tag("unit")
class ActiveMvpModuleReadmeTest {

    private static final Path MODULES_DOCS = Path.of("docs", "modules");
    private static final Path MODULES_INDEX = MODULES_DOCS.resolve("README.md");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path MODULE_JAVA_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");

    /** Active MVP modules (SKB §6.4 package names). */
    private static final Set<String> ACTIVE_MVP_MODULES = activeMvpModules();

    private static final List<String> REQUIRED_README_SECTIONS = List.of(
            "## Purpose",
            "## Package",
            "## Owns",
            "## API surface",
            "## Database",
            "## Access policy",
            "## Audit",
            "## Standard layout",
            "## Tests");

    @Test
    void should_addModuleReadmeForEachActiveMvpModule() throws IOException {
        assertThat(MODULES_DOCS).isDirectory();

        for (String module : ACTIVE_MVP_MODULES) {
            Path readme = MODULES_DOCS.resolve(module).resolve("README.md");
            assertThat(readme)
                    .as("Active MVP module '%s' must have docs/modules/%s/README.md", module, module)
                    .exists()
                    .isRegularFile();

            String content = Files.readString(readme, StandardCharsets.UTF_8);
            assertThat(content.length())
                    .as("Module README for '%s' must be substantive", module)
                    .isGreaterThan(300);

            assertThat(content)
                    .as("Module README for '%s' must identify the module", module)
                    .contains("Module README")
                    .contains("`" + module + "`")
                    .contains("com.ikal.ops." + module);

            for (String section : REQUIRED_README_SECTIONS) {
                assertThat(content)
                        .as("Module README for '%s' must include section %s", module, section)
                        .contains(section);
            }
        }
    }

    @Test
    void should_listAllActiveMvpModulesInModulesIndex() throws IOException {
        assertThat(MODULES_INDEX).exists().isRegularFile();
        String index = Files.readString(MODULES_INDEX, StandardCharsets.UTF_8);

        assertThat(index)
                .contains("## Active MVP module README files")
                .contains(
                        "**Add module README files for each active MVP module.**");

        for (String module : ACTIVE_MVP_MODULES) {
            assertThat(index)
                    .as("docs/modules/README.md must link to %s/README.md", module)
                    .contains(module + "/README.md")
                    .contains("`" + module + "`");
        }
    }

    @Test
    void should_alignReadmeModulesWithJavaPackages() {
        for (String module : ACTIVE_MVP_MODULES) {
            assertThat(MODULE_JAVA_ROOT.resolve(module))
                    .as("Active MVP module '%s' must exist as Java package", module)
                    .isDirectory();
            assertThat(MODULES_DOCS.resolve(module).resolve("README.md"))
                    .as("Active MVP module '%s' must have matching docs README", module)
                    .exists();
        }
    }

    @Test
    void should_documentActiveMvpModuleReadmeRule() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Active MVP module README files")
                .contains("**Add module README files for each active MVP module.**")
                .contains("docs/modules/<module>/README.md");
    }

    @Test
    void should_includeModuleReadmeRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("adds module readme files for each active mvp module")
                .contains("**add module readme files for each active mvp module.**");
    }

    @Test
    void should_coverExactlySkbActiveMvpModuleSet() {
        assertThat(ACTIVE_MVP_MODULES)
                .containsExactlyInAnyOrder(
                        "common",
                        "config",
                        "security",
                        "audit",
                        "organization",
                        "legalentity",
                        "brand",
                        "outlet",
                        "kitchen",
                        "product",
                        "menu",
                        "order",
                        "payment",
                        "customer",
                        "complaint",
                        "content",
                        "recruitment",
                        "hr",
                        "notification",
                        "file",
                        "integration");
        assertThat(ACTIVE_MVP_MODULES).hasSize(21);
    }

    private static Set<String> activeMvpModules() {
        return new LinkedHashSet<>(List.of(
                "common",
                "config",
                "security",
                "audit",
                "organization",
                "legalentity",
                "brand",
                "outlet",
                "kitchen",
                "product",
                "menu",
                "order",
                "payment",
                "customer",
                "complaint",
                "content",
                "recruitment",
                "hr",
                "notification",
                "file",
                "integration"));
    }
}
