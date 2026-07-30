package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB-aligned rule: each top-level module under {@code com.ikal.ops} has
 * {@code package-info.java} documentation.
 */
@Tag("unit")
class ModulePackageInfoDocumentationTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ROOT_PACKAGE_INFO = MODULE_ROOT.resolve("package-info.java");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");

    @Test
    void should_ensureEachModuleHasPackageInfoDocumentation() throws IOException {
        assertThat(MODULE_ROOT).isDirectory();

        List<String> modules = listTopLevelModules();
        assertThat(modules)
                .as("Expected modular monolith top-level modules under com.ikal.ops")
                .isNotEmpty()
                .hasSizeGreaterThanOrEqualTo(20);

        List<String> missing = new ArrayList<>();
        List<String> invalid = new ArrayList<>();

        for (String module : modules) {
            Path packageInfo = MODULE_ROOT.resolve(module).resolve("package-info.java");
            if (!Files.isRegularFile(packageInfo)) {
                missing.add(module);
                continue;
            }
            String content = Files.readString(packageInfo, StandardCharsets.UTF_8);
            if (!isValidModulePackageInfo(module, content)) {
                invalid.add(module);
            }
        }

        assertThat(missing)
                .as("Each module must have package-info.java documentation; missing: %s", missing)
                .isEmpty();
        assertThat(invalid)
                .as(
                        "Each module package-info must declare package, include Javadoc, and be substantive; invalid: %s",
                        invalid)
                .isEmpty();
    }

    @Test
    void should_documentRootComIkalOpsPackage() throws IOException {
        assertThat(ROOT_PACKAGE_INFO)
                .as("Root package com.ikal.ops should have package-info documentation")
                .exists()
                .isRegularFile();

        String content = Files.readString(ROOT_PACKAGE_INFO, StandardCharsets.UTF_8);
        assertThat(content)
                .contains("package com.ikal.ops;")
                .contains("/**")
                .containsIgnoringCase("modular");
        assertThat(content.trim().length()).isGreaterThan(80);
    }

    @Test
    void should_documentPackageInfoRequirementInArchitectureDocs() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Module package-info documentation")
                .contains("**Ensure each module has package-info documentation.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("package-info.java")
                .contains("each top-level module")
                .contains("javadoc");

        assertThat(packageStructure)
                .contains("## Module package-info documentation")
                .contains("**Ensure each module has package-info documentation.**");
    }

    @Test
    void should_includePackageInfoRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("ensures each module has package-info documentation")
                .contains("**ensure each module has package-info documentation.**");
    }

    @Test
    void should_coverActiveMvpAndPostMvpExampleModules() throws IOException {
        // Spot-check representative modules from both MVP and post-MVP sets.
        for (String module : List.of(
                "common",
                "security",
                "audit",
                "organization",
                "brand",
                "legalentity",
                "outlet",
                "kitchen",
                "product",
                "order",
                "payment",
                "loyalty",
                "wallet",
                "accounting",
                "payroll")) {
            Path packageInfo = MODULE_ROOT.resolve(module).resolve("package-info.java");
            assertThat(packageInfo)
                    .as("Module '%s' must have package-info documentation", module)
                    .exists()
                    .isRegularFile();
            assertThat(isValidModulePackageInfo(module, Files.readString(packageInfo, StandardCharsets.UTF_8)))
                    .as("Module '%s' package-info must be valid", module)
                    .isTrue();
        }
    }

    private static List<String> listTopLevelModules() throws IOException {
        try (Stream<Path> stream = Files.list(MODULE_ROOT)) {
            return stream
                    .filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> !name.startsWith("."))
                    .sorted()
                    .toList();
        }
    }

    private static boolean isValidModulePackageInfo(String module, String content) {
        if (content == null || content.isBlank()) {
            return false;
        }
        String expectedPackage = "package com.ikal.ops." + module + ";";
        if (!content.contains(expectedPackage)) {
            return false;
        }
        if (!content.contains("/**") || !content.contains("*/")) {
            return false;
        }
        // Substantive documentation, not an empty stub.
        if (content.trim().length() < 80) {
            return false;
        }
        // Should describe the module somehow (name or generic module wording).
        String lower = content.toLowerCase(Locale.ROOT);
        return lower.contains(module.toLowerCase(Locale.ROOT)) || lower.contains("module");
    }
}
