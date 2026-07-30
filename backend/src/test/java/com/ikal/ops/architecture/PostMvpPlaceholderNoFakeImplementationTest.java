package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB §6.4: post-MVP package placeholders may be kept only when they contain
 * no fake business implementation.
 */
@Tag("unit")
class PostMvpPlaceholderNoFakeImplementationTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path QUARANTINE_DOC = Path.of("docs", "architecture", "POST_MVP_PACKAGE_QUARANTINE.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");

    /**
     * Post-MVP / non-active-MVP package placeholders (same set as quarantine registry).
     * These may exist only as empty shells + package-info.
     */
    private static final Set<String> POST_MVP_PLACEHOLDER_MODULES = Set.of(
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

    /** Filename patterns that look like fake or premature business types. */
    private static final List<String> FORBIDDEN_TYPE_NAME_HINTS = List.of(
            "Service",
            "Controller",
            "Repository",
            "Entity",
            "Mapper",
            "Request",
            "Response",
            "Command",
            "Query",
            "Dto",
            "Fake",
            "Stub",
            "Dummy",
            "Mock",
            "Todo",
            "NotImplemented");

    @Test
    void should_keepPostMvpPlaceholdersOnlyWithoutFakeBusinessImplementation() throws IOException {
        List<String> fakeOrBusinessTypes = new ArrayList<>();

        for (String module : POST_MVP_PLACEHOLDER_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("Post-MVP placeholder module '%s' may be kept as a shell", module)
                    .isDirectory();

            try (Stream<Path> paths = Files.walk(modulePath)) {
                paths.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".java"))
                        .forEach(path -> {
                            String fileName = path.getFileName().toString();
                            if (!"package-info.java".equals(fileName)) {
                                fakeOrBusinessTypes.add(
                                        module + "/" + modulePath.relativize(path).toString().replace('\\', '/'));
                            }
                        });
            }
        }

        assertThat(fakeOrBusinessTypes)
                .as(
                        "Post-MVP placeholders must contain no fake business implementation "
                                + "(only package-info.java allowed); found: %s",
                        fakeOrBusinessTypes)
                .isEmpty();
    }

    @Test
    void should_allowOnlyPackageInfoJavaInPostMvpPlaceholders() throws IOException {
        for (String module : POST_MVP_PLACEHOLDER_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            List<String> javaFiles;
            try (Stream<Path> paths = Files.walk(modulePath)) {
                javaFiles = paths
                        .filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".java"))
                        .map(path -> path.getFileName().toString())
                        .sorted()
                        .toList();
            }

            assertThat(javaFiles)
                    .as("Module '%s' may keep package-info only (no other Java types)", module)
                    .isNotEmpty()
                    .allMatch("package-info.java"::equals);
        }
    }

    @Test
    void should_notContainFakeImplementationMarkersInPostMvpPackageInfo() throws IOException {
        // package-info may mention "fake" as a forbidden word; it must not describe an implemented feature.
        for (String module : POST_MVP_PLACEHOLDER_MODULES) {
            String content = Files.readString(
                    MODULE_ROOT.resolve(module).resolve("package-info.java"), StandardCharsets.UTF_8);
            String lower = content.toLowerCase(Locale.ROOT);

            assertThat(lower)
                    .as("Placeholder '%s' package-info must remain a quarantine/placeholder doc", module)
                    .contains("quarantine");
            assertThat(lower)
                    .as("Placeholder '%s' must not claim production readiness", module)
                    .doesNotContain("production ready")
                    .doesNotContain("fully implemented")
                    .doesNotContain("mvp complete");
        }
    }

    @Test
    void should_documentNoFakeBusinessImplementationKeepRule() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String quarantineDoc = Files.readString(QUARANTINE_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Post-MVP placeholders: no fake implementation")
                .contains(
                        "**Keep post-MVP package placeholders only if they contain no fake business implementation.**");

        assertThat(quarantineDoc)
                .contains("## No fake business implementation (keep rule)")
                .contains(
                        "**Keep post-MVP package placeholders only if they contain no fake business implementation.**");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("no fake business implementation");
    }

    @Test
    void should_includeNoFakeImplementationRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains(
                        "keeps post-mvp package placeholders only if they contain no fake business implementation")
                .contains(
                        "**keep post-mvp package placeholders only if they contain no fake business implementation.**");
    }

    @Test
    void should_rejectFilenameHintsThatLookLikePrematureBusinessTypes() throws IOException {
        // Defense in depth: even if a non-package-info file appears, flag common fake/stub names.
        List<String> suspicious = new ArrayList<>();
        for (String module : POST_MVP_PLACEHOLDER_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            try (Stream<Path> paths = Files.walk(modulePath)) {
                paths.filter(Files::isRegularFile)
                        .map(path -> path.getFileName().toString())
                        .filter(name -> name.endsWith(".java"))
                        .filter(name -> !"package-info.java".equals(name))
                        .forEach(name -> {
                            for (String hint : FORBIDDEN_TYPE_NAME_HINTS) {
                                if (name.contains(hint)) {
                                    suspicious.add(module + "/" + name);
                                    break;
                                }
                            }
                        });
            }
        }
        assertThat(suspicious)
                .as("No premature business-type filenames under post-MVP placeholders: %s", suspicious)
                .isEmpty();
    }
}
