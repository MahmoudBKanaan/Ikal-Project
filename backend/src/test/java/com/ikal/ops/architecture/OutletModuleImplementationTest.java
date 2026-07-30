package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: implement Outlet under {@code outlet} (not organization).
 */
@Tag("unit")
class OutletModuleImplementationTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path OUTLET_ROOT = MODULE_ROOT.resolve("outlet");
    private static final Path ORGANIZATION_ROOT = MODULE_ROOT.resolve("organization");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path MODULE_DOC = Path.of("docs", "modules", "organization.md");

    private static final List<String> REQUIRED_MAIN_FILES = List.of(
            "api/OutletController.java",
            "domain/Outlet.java",
            "domain/OutletType.java",
            "domain/OutletStatus.java",
            "dto/CreateOutletCommand.java",
            "dto/UpdateOutletCommand.java",
            "dto/OutletResponse.java",
            "dto/OutletSearchQuery.java",
            "mapper/OutletMapper.java",
            "repository/OutletRepository.java",
            "service/OutletService.java",
            "service/DefaultOutletService.java");

    @Test
    void should_implementOutletUnderOutletPackage() throws IOException {
        assertThat(OUTLET_ROOT).isDirectory();
        for (String relativePath : REQUIRED_MAIN_FILES) {
            Path file = OUTLET_ROOT.resolve(relativePath);
            assertThat(file)
                    .as("Outlet implementation must exist under outlet: %s", relativePath)
                    .exists()
                    .isRegularFile();
            assertThat(Files.readString(file, StandardCharsets.UTF_8))
                    .contains("package com.ikal.ops.outlet.")
                    .doesNotContain("package com.ikal.ops.organization.");
        }
    }

    @Test
    void should_haveExactlyOneOutletDeclarationOwnedByOutletDomain() throws IOException {
        Path expected = OUTLET_ROOT.resolve("domain").resolve("Outlet.java").normalize();
        List<Path> declarations;
        try (Stream<Path> paths = Files.walk(MODULE_ROOT)) {
            declarations = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(OutletModuleImplementationTest::declaresOutlet)
                    .map(Path::normalize)
                    .toList();
        }

        assertThat(declarations)
                .as("Outlet must have one declaration owned by com.ikal.ops.outlet.domain")
                .containsExactly(expected);
    }

    @Test
    void should_notHostOutletImplementationUnderOrganization() throws IOException {
        assertThat(ORGANIZATION_ROOT).isDirectory();
        assertThat(ORGANIZATION_ROOT.resolve("domain").resolve("Outlet.java")).doesNotExist();
        assertThat(ORGANIZATION_ROOT.resolve("service").resolve("DefaultOutletService.java")).doesNotExist();
        assertThat(ORGANIZATION_ROOT.resolve("repository").resolve("OutletRepository.java")).doesNotExist();
    }

    @Test
    void should_declareOutletEntityAgainstOutletsTableWithOptionalLegalEntity() throws IOException {
        String source = Files.readString(OUTLET_ROOT.resolve("domain").resolve("Outlet.java"), StandardCharsets.UTF_8);
        assertThat(source)
                .contains("package com.ikal.ops.outlet.domain;")
                .contains("@Table(name = \"outlets\")")
                .contains("class Outlet")
                .contains("legalEntityId")
                .contains("brandId")
                .contains("OutletType")
                .contains("OutletStatus");

        // Add nullable legal_entity_id to outlets (SKB §18.4 / V27)
        assertThat(source).contains("@Column(name = \"legal_entity_id\"");
        assertThat(source).contains("Optional legal entity");
        assertThat(source).doesNotContain("@Column(name = \"legal_entity_id\", nullable = false");
    }

    @Test
    void should_defineSkbOutletTypeValues() throws IOException {
        String source = Files.readString(OUTLET_ROOT.resolve("domain").resolve("OutletType.java"), StandardCharsets.UTF_8);
        assertThat(source)
                .contains("PHYSICAL_BRANCH")
                .contains("DRIVE_THROUGH")
                .contains("CLOUD_KITCHEN_LOCATION")
                .contains("PICKUP_POINT");
    }

    @Test
    void should_exposeStandardOutletModuleSubpackages() {
        for (String subpackage : List.of("api", "domain", "dto", "event", "mapper", "repository", "service")) {
            assertThat(OUTLET_ROOT.resolve(subpackage)).isDirectory();
        }
    }

    @Test
    void should_documentOutletImplementationUnderOutletModule() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String moduleDoc = Files.readString(MODULE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Outlet module implementation")
                .contains("**Implement Outlet under `outlet`.**");

        assertThat(alignment.toLowerCase(Locale.ROOT))
                .contains("com.ikal.ops.outlet")
                .contains("physical branch")
                .contains("legalentityid");

        assertThat(moduleDoc)
                .contains("## Outlet implementation")
                .contains("**Implement Outlet under `outlet`.**");
    }

    @Test
    void should_includeOutletImplementationInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        assertThat(alignment)
                .contains("implements outlet under `outlet`")
                .contains("**implement outlet under `outlet`.**");
    }

    private static boolean declaresOutlet(Path path) {
        try {
            String source = Files.readString(path, StandardCharsets.UTF_8);
            return source.matches("(?s).*\\b(class|record)\\s+Outlet\\b.*");
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect " + path, exception);
        }
    }
}
