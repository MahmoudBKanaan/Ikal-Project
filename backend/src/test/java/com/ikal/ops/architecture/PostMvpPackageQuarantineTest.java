package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: quarantine (or remove) non-MVP package placeholders that create confusion.
 * Quarantined modules must not contain business implementation until explicitly started.
 */
@Tag("unit")
class PostMvpPackageQuarantineTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path QUARANTINE_DOC = Path.of("docs", "architecture", "POST_MVP_PACKAGE_QUARANTINE.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");

    /** Active MVP packages (SKB §6.4) — must not be quarantined. */
    private static final Set<String> ACTIVE_MVP_MODULES = Set.of(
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

    /** Non-MVP / post-MVP placeholders currently quarantined in the repository. */
    private static final Set<String> QUARANTINED_MODULES = Set.of(
            "loyalty",
            "wallet",
            "coupon",
            "crm",
            "delivery",
            "marketing",
            "social",
            "analytics",
            "bottleneck",
            "inventory",
            "purchasing",
            "waste",
            "accounting",
            "vat",
            "zatca",
            "payroll",
            "attendance",
            "cashier",
            "devproject");

    @Test
    void should_quarantineNonMvpPackagePlaceholders() {
        for (String module : QUARANTINED_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("Quarantined package '%s' remains as map shell (not silently deleted)", module)
                    .isDirectory();

            Path packageInfo = modulePath.resolve("package-info.java");
            assertThat(packageInfo)
                    .as("Quarantined package '%s' must document quarantine in package-info", module)
                    .exists()
                    .isRegularFile();
        }
    }

    @Test
    void should_markQuarantinedPackageInfoWithQuarantineBanner() throws IOException {
        for (String module : QUARANTINED_MODULES) {
            String content = Files.readString(
                    MODULE_ROOT.resolve(module).resolve("package-info.java"), StandardCharsets.UTF_8);
            String lower = content.toLowerCase(Locale.ROOT);

            assertThat(lower)
                    .as("package-info for '%s' must state quarantine", module)
                    .contains("quarantine");
            assertThat(content)
                    .as("package-info for '%s' must use quarantine banner language", module)
                    .contains("QUARANTINED")
                    .contains("package com.ikal.ops." + module + ";");
            assertThat(lower)
                    .as("package-info for '%s' must forbid premature implementation", module)
                    .contains("must")
                    .contains("not");
        }
    }

    @Test
    void should_forbidBusinessImplementationInsideQuarantinedPackages() throws IOException {
        List<String> violations = new ArrayList<>();

        for (String module : QUARANTINED_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            try (Stream<Path> paths = Files.walk(modulePath)) {
                paths.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".java"))
                        .forEach(path -> {
                            String name = path.getFileName().toString();
                            if (!"package-info.java".equals(name)) {
                                violations.add(modulePath.relativize(path).toString().replace('\\', '/'));
                            }
                        });
            }
        }

        assertThat(violations)
                .as(
                        "Quarantined non-MVP packages must not contain business Java types (only package-info); found: %s",
                        violations)
                .isEmpty();
    }

    @Test
    void should_notQuarantineActiveMvpModules() throws IOException {
        for (String module : ACTIVE_MVP_MODULES) {
            Path packageInfo = MODULE_ROOT.resolve(module).resolve("package-info.java");
            assertThat(packageInfo)
                    .as("Active MVP module '%s' must keep package-info", module)
                    .exists();
            String content = Files.readString(packageInfo, StandardCharsets.UTF_8);
            assertThat(content)
                    .as("Active MVP module '%s' must not carry POST-MVP quarantine banner", module)
                    .doesNotContain("POST-MVP / NON-MVP PACKAGE QUARANTINE")
                    .doesNotContain("QUARANTINED module package");
        }
    }

    @Test
    void should_keepQuarantineRegistryAndActiveMvpSetsDisjoint() {
        Set<String> overlap = new LinkedHashSet<>(QUARANTINED_MODULES);
        overlap.retainAll(ACTIVE_MVP_MODULES);
        assertThat(overlap)
                .as("A package cannot be both active MVP and quarantined")
                .isEmpty();
    }

    @Test
    void should_documentRemoveOrQuarantineRule() throws IOException {
        assertThat(QUARANTINE_DOC)
                .as("POST_MVP_PACKAGE_QUARANTINE.md must exist")
                .exists()
                .isRegularFile();

        String quarantineDoc = Files.readString(QUARANTINE_DOC, StandardCharsets.UTF_8);
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(quarantineDoc)
                .contains("## Purpose")
                .contains(
                        "**Remove or quarantine package placeholders that are not used by MVP if they create confusion.**")
                .contains("## Quarantined packages (current registry)")
                .contains("loyalty")
                .contains("payroll")
                .contains("platformorder");

        assertThat(alignment)
                .contains("## Post-MVP package quarantine")
                .contains(
                        "**Remove or quarantine package placeholders that are not used by MVP if they create confusion.**");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("quarantine")
                .contains("post-mvp");
    }

    @Test
    void should_includeQuarantineRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains(
                        "removes or quarantines package placeholders that are not used by mvp if they create confusion")
                .contains(
                        "**remove or quarantine package placeholders that are not used by mvp if they create confusion.**");
    }

    @Test
    void should_listAllQuarantinedModulesInRegistryDoc() throws IOException {
        String quarantineDoc = Files.readString(QUARANTINE_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        for (String module : QUARANTINED_MODULES) {
            assertThat(quarantineDoc)
                    .as("Quarantine registry must list module '%s'", module)
                    .contains("`" + module + "`")
                    .contains(module);
        }
    }
}
