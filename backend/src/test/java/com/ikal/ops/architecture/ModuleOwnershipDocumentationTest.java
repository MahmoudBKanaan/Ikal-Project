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
 * Guards SKB rule: module ownership documentation exists for coding agents.
 *
 * <p>Does not execute application runtime tests; this is a documentation architecture unit test.
 */
@Tag("unit")
class ModuleOwnershipDocumentationTest {

    private static final Path OWNERSHIP_DOC = Path.of("docs", "architecture", "MODULE_OWNERSHIP.md");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULES_INDEX = Path.of("docs", "modules", "README.md");

    private static final String MANDATORY_STATEMENT =
            "**Add module ownership documentation for coding agents.**";

    private static final Set<String> ACTIVE_MVP_MODULES = activeMvpModules();

    private static final List<String> REQUIRED_OWNERSHIP_SECTIONS = List.of(
            "## Purpose",
            "## Mandatory statement",
            "## Coding-agent ownership rules",
            "## Active MVP module ownership matrix",
            "## Organization family ownership",
            "## Entity → module quick map",
            "## Allowed dependency direction",
            "## Post-MVP / quarantined packages",
            "## Anti-patterns");

    @Test
    void should_addModuleOwnershipDocumentationForCodingAgents() throws IOException {
        assertThat(OWNERSHIP_DOC)
                .as("Module ownership doc must exist at docs/architecture/MODULE_OWNERSHIP.md")
                .exists()
                .isRegularFile();

        String content = Files.readString(OWNERSHIP_DOC, StandardCharsets.UTF_8);

        assertThat(content.length())
                .as("Module ownership documentation must be substantive")
                .isGreaterThan(2000);

        assertThat(content)
                .contains("# Module Ownership Documentation (Coding Agents)")
                .contains(MANDATORY_STATEMENT)
                .contains("coding agents")
                .contains("com.ikal.ops");

        for (String section : REQUIRED_OWNERSHIP_SECTIONS) {
            assertThat(content)
                    .as("MODULE_OWNERSHIP.md must include section %s", section)
                    .contains(section);
        }
    }

    @Test
    void should_documentOwnershipForEveryActiveMvpModule() throws IOException {
        String content = Files.readString(OWNERSHIP_DOC, StandardCharsets.UTF_8);

        for (String module : ACTIVE_MVP_MODULES) {
            assertThat(content)
                    .as("Ownership matrix must mention active MVP module `%s`", module)
                    .contains("`" + module + "`")
                    .contains("**`" + module + "`**");
        }

        assertThat(content)
                .contains("IkalCompany")
                .contains("LegalEntity")
                .contains("Brand")
                .contains("Outlet")
                .contains("Kitchen")
                .contains("BrandKitchen")
                .contains("AppUser")
                .contains("AuditEvent")
                .contains("MenuItem")
                .contains("Order")
                .contains("FileAsset");
    }

    @Test
    void should_documentOrganizationFamilySplitOwnership() throws IOException {
        String content = Files.readString(OWNERSHIP_DOC, StandardCharsets.UTF_8);

        assertThat(content)
                .contains("organization")
                .contains("legalentity")
                .contains("brand")
                .contains("outlet")
                .contains("kitchen")
                .containsIgnoringCase("Do **not** place brand/LE/outlet/kitchen domain types under `organization`");
    }

    @Test
    void should_documentOwnershipRuleInAlignmentAndPackageDocs() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String modulesIndex = Files.readString(MODULES_INDEX, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Module ownership documentation for coding agents")
                .contains(MANDATORY_STATEMENT)
                .contains("MODULE_OWNERSHIP.md");

        assertThat(packageStructure)
                .contains("## Module ownership (coding agents)")
                .contains(MANDATORY_STATEMENT)
                .contains("MODULE_OWNERSHIP.md");

        assertThat(modulesIndex)
                .contains("## Module ownership (coding agents)")
                .contains(MANDATORY_STATEMENT)
                .contains("MODULE_OWNERSHIP.md");
    }

    @Test
    void should_includeOwnershipRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("adds module ownership documentation for coding agents")
                .contains("**add module ownership documentation for coding agents.**");
    }

    @Test
    void should_coverExactlySkbActiveMvpModuleSetInOwnershipDoc() throws IOException {
        String content = Files.readString(OWNERSHIP_DOC, StandardCharsets.UTF_8);

        assertThat(ACTIVE_MVP_MODULES).hasSize(21);

        for (String module : ACTIVE_MVP_MODULES) {
            assertThat(content).contains("**`" + module + "`**");
        }

        // Explicit non-ownership / quarantine signal for a known post-MVP package
        assertThat(content)
                .containsIgnoringCase("quarantine")
                .contains("loyalty")
                .contains("accounting");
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
