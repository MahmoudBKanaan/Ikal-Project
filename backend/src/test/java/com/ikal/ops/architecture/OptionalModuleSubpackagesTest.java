package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB §6.5 optional subpackages: policy, validation, command, query, integration —
 * created where needed (not forced onto every empty shell).
 */
@Tag("unit")
class OptionalModuleSubpackagesTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path SKB_V3 = Path.of("Server knowledge base V3.txt");

    private static final Set<String> OPTIONAL_SUBPACKAGES =
            Set.of("policy", "validation", "command", "query", "integration");

    /** Need-driven placement currently reserved in the codebase. */
    private static final Map<String, Set<String>> NEEDED_OPTIONAL_SUBPACKAGES = neededOptionalSubpackages();

    @Test
    void should_addOptionalSubpackagesWhereNeeded() {
        NEEDED_OPTIONAL_SUBPACKAGES.forEach((module, subs) -> {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("Module '%s' that needs optional subpackages must exist", module)
                    .isDirectory();
            for (String sub : subs) {
                assertThat(OPTIONAL_SUBPACKAGES).contains(sub);
                assertThat(modulePath.resolve(sub))
                        .as("Module '%s' must have optional subpackage '%s' where needed (SKB §6.5)", module, sub)
                        .isDirectory();
            }
        });
    }

    @Test
    void should_defineOnlySkbOptionalSubpackageNames() {
        assertThat(OPTIONAL_SUBPACKAGES)
                .containsExactlyInAnyOrder("policy", "validation", "command", "query", "integration");
    }

    @Test
    void should_notRequireAllOptionalSubpackagesOnEmptyPlaceholderModules() {
        // Empty-ish MVP shells may omit optional packages until domain work needs them.
        List<String> placeholderModules = List.of("product", "menu", "order", "customer", "content", "recruitment");
        for (String module : placeholderModules) {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath).isDirectory();
            // Must still have standard layout; optional may be absent.
            for (String standard : List.of("domain", "repository", "service", "api", "dto", "mapper", "event")) {
                assertThat(modulePath.resolve(standard)).isDirectory();
            }
            // Not required to have all five optional packages.
            long optionalPresent = OPTIONAL_SUBPACKAGES.stream()
                    .filter(sub -> Files.isDirectory(modulePath.resolve(sub)))
                    .count();
            assertThat(optionalPresent)
                    .as("Placeholder module '%s' should not be forced to own all optional subpackages", module)
                    .isLessThan(OPTIONAL_SUBPACKAGES.size());
        }
    }

    @Test
    void should_documentOptionalSubpackagesWhereNeeded() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Optional module subpackages (where needed)")
                .contains(
                        "**Add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("where needed")
                .contains("policy")
                .contains("validation")
                .contains("command")
                .contains("query")
                .contains("integration")
                .contains("do **not** create all five optional packages on every");

        assertThat(packageStructure)
                .contains("## Optional Module Subpackages (where needed)")
                .contains(
                        "**Add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**");
    }

    @Test
    void should_includeOptionalSubpackagesInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains(
                        "adds optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed")
                .contains(
                        "**add optional `policy`, `validation`, `command`, `query`, and `integration` subpackages where needed.**");
    }

    @Test
    void should_listOptionalSubpackagesInSkb() throws IOException {
        String skb = Files.readString(SKB_V3, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        int start = skb.indexOf("optional subpackages");
        assertThat(start).isGreaterThanOrEqualTo(0);
        String slice = skb.substring(start, Math.min(skb.length(), start + 400));
        assertThat(slice)
                .contains("command")
                .contains("query")
                .contains("policy")
                .contains("validation")
                .contains("integration");
    }

    @Test
    void should_onlyUseAllowedOptionalSubpackageDirectoryNamesWhenPresent() throws IOException {
        // Any optional-style sibling of a standard module layout should use SKB names only.
        try (Stream<Path> modules = Files.list(MODULE_ROOT)) {
            List<Path> moduleDirs = modules.filter(Files::isDirectory).toList();
            for (Path moduleDir : moduleDirs) {
                try (Stream<Path> children = Files.list(moduleDir)) {
                    Set<String> childNames = children
                            .filter(Files::isDirectory)
                            .map(path -> path.getFileName().toString())
                            .collect(Collectors.toSet());
                    for (String name : childNames) {
                        if (OPTIONAL_SUBPACKAGES.contains(name) || isStandardOrKnownExtra(name)) {
                            continue;
                        }
                        // Fail only on near-miss renames of optional concepts
                        assertThat(name.toLowerCase(Locale.ROOT))
                                .as("Module %s has unexpected policy/validation-like package '%s'", moduleDir.getFileName(), name)
                                .doesNotContain("policies")
                                .doesNotContain("validators")
                                .doesNotContain("commands")
                                .doesNotContain("queries")
                                .doesNotContain("integrations");
                    }
                }
            }
        }
    }

    private static boolean isStandardOrKnownExtra(String name) {
        return Set.of(
                        "api",
                        "domain",
                        "dto",
                        "event",
                        "mapper",
                        "repository",
                        "service",
                        "context",
                        "exception",
                        "i18n",
                        "config",
                        "audit")
                .contains(name);
    }

    private static Map<String, Set<String>> neededOptionalSubpackages() {
        Map<String, Set<String>> map = new LinkedHashMap<>();
        map.put("common", Set.of("policy", "validation", "command", "query", "integration"));
        map.put("security", Set.of("policy", "validation", "command", "query"));
        map.put("audit", Set.of("policy", "command", "query"));
        map.put("organization", Set.of("policy", "validation", "command", "query"));
        map.put("legalentity", Set.of("policy", "validation", "command", "query"));
        map.put("brand", Set.of("policy", "validation", "command", "query"));
        map.put("outlet", Set.of("policy", "validation", "command", "query"));
        map.put("kitchen", Set.of("policy", "validation", "command", "query"));
        map.put("file", Set.of("policy", "validation", "integration"));
        map.put("notification", Set.of("policy", "validation", "command", "integration"));
        map.put("integration", Set.of("policy", "validation", "command", "query"));
        map.put("payment", Set.of("policy", "validation", "command", "query", "integration"));
        return map;
    }
}
