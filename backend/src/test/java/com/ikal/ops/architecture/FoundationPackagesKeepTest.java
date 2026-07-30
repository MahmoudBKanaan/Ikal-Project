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
 * Guards SKB v3 foundation package keep-rule: keep {@code common}, {@code config},
 * {@code security}, and {@code audit}.
 */
@Tag("unit")
class FoundationPackagesKeepTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path SKB_V3 = Path.of("Server knowledge base V3.txt");

    private static final List<String> FOUNDATION_PACKAGES = List.of("common", "config", "security", "audit");

    @Test
    void should_keepCommonConfigSecurityAndAuditPackagesOnDisk() {
        assertThat(MODULE_ROOT)
                .as("Package root com.ikal.ops must exist")
                .isDirectory();

        for (String packageName : FOUNDATION_PACKAGES) {
            Path packagePath = MODULE_ROOT.resolve(packageName);
            assertThat(packagePath)
                    .as("Foundation package '%s' must be kept under com.ikal.ops (SKB §6.3–§6.4)", packageName)
                    .exists()
                    .isDirectory();
        }
    }

    @Test
    void should_keepFoundationPackageJavaSourcesPresent() throws IOException {
        assertThat(javaFileCount(MODULE_ROOT.resolve("common")))
                .as("common must remain a real foundation package with Java sources")
                .isPositive();
        assertThat(javaFileCount(MODULE_ROOT.resolve("security")))
                .as("security must remain a real foundation package with Java sources")
                .isPositive();
        assertThat(javaFileCount(MODULE_ROOT.resolve("audit")))
                .as("audit must remain a real foundation package with Java sources")
                .isPositive();
        assertThat(javaFileCount(MODULE_ROOT.resolve("config")))
                .as("config must remain a kept foundation package (at least package-info or configuration types)")
                .isPositive();
    }

    @Test
    void should_declareKeepCommonConfigSecurityAndAuditInAlignmentDoc() throws IOException {
        assertThat(ALIGNMENT_DOC).exists().isRegularFile();

        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(content)
                .as("Alignment doc must include Foundation packages (must keep) section")
                .contains("## Foundation packages (must keep)");

        assertThat(content)
                .as("Alignment doc must include the mandatory keep statement")
                .contains("### Mandatory statement")
                .contains("**Keep `common`, `config`, `security`, and `audit`.**");

        assertThat(normalized)
                .as("Alignment doc must state keep rule in plain form for agents")
                .contains("keep `common`, `config`, `security`, and `audit`")
                .contains("permanent foundation")
                .contains("active mvp modules");

        assertThat(content)
                .as("Alignment doc must describe each foundation package role")
                .contains("| **`common`**")
                .contains("| **`config`**")
                .contains("| **`security`**")
                .contains("| **`audit`**");

        assertThat(normalized)
                .as("Keep rule must forbid deletion and post-MVP demotion")
                .contains("do not remove")
                .contains("do not mark them post-mvp");
    }

    @Test
    void should_listFoundationPackagesInPackageStructureDoc() throws IOException {
        assertThat(PACKAGE_STRUCTURE_DOC).exists().isRegularFile();

        String content = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(content)
                .as("PACKAGE_STRUCTURE.md must include foundation keep section")
                .contains("## Foundation packages (must keep)");

        assertThat(normalized)
                .as("PACKAGE_STRUCTURE.md must state keep common, config, security, and audit")
                .contains("keep `common`, `config`, `security`, and `audit`");

        // Top-level package map must list all four (config is required by SKB §6.3).
        assertThat(content)
                .contains("  common\n")
                .contains("  config\n")
                .contains("  security\n")
                .contains("  audit\n");
    }

    @Test
    void should_listFoundationPackagesAsActiveMvpModulesInSkb() throws IOException {
        assertThat(SKB_V3).exists().isRegularFile();

        String skb = Files.readString(SKB_V3, StandardCharsets.UTF_8);
        String normalized = skb.toLowerCase(Locale.ROOT);

        assertThat(normalized)
                .as("SKB v3 must list Active MVP modules including foundation packages")
                .contains("active mvp modules");

        int activeSection = normalized.indexOf("active mvp modules");
        assertThat(activeSection).isGreaterThanOrEqualTo(0);
        String activeSlice = normalized.substring(activeSection, Math.min(normalized.length(), activeSection + 800));

        assertThat(activeSlice)
                .as("SKB Active MVP list must include common, config, security, and audit")
                .contains("common")
                .contains("config")
                .contains("security")
                .contains("audit");
    }

    @Test
    void should_includeKeepRuleInAlignedChangeChecklist() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(normalized)
                .as("Aligned-change checklist must require keeping foundation packages")
                .contains("keeps `common`, `config`, `security`, and `audit`");

        assertThat(normalized)
                .as("Coding-agent quick rules must restate the keep rule")
                .contains("**keep `common`, `config`, `security`, and `audit`.**");
    }

    private static long javaFileCount(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return 0L;
        }
        try (var stream = Files.walk(directory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .count();
        }
    }
}
