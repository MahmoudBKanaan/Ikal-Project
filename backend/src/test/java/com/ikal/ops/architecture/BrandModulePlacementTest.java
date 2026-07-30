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
 * Guards SKB rule: Brand implementation must live under {@code brand},
 * not under {@code organization}.
 */
@Tag("unit")
class BrandModulePlacementTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST_ROOT = Path.of("src", "test", "java", "com", "ikal", "ops");
    private static final Path BRAND_ROOT = MODULE_ROOT.resolve("brand");
    private static final Path ORGANIZATION_ROOT = MODULE_ROOT.resolve("organization");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULE_DOC = Path.of("docs", "modules", "organization.md");

    private static final List<String> REQUIRED_BRAND_MAIN_FILES = List.of(
            "api/BrandController.java",
            "domain/Brand.java",
            "domain/BrandType.java",
            "domain/BrandStatus.java",
            "domain/BrandPositioning.java",
            "dto/DeactivateBrandRequest.java",
            "dto/CreateBrandCommand.java",
            "dto/UpdateBrandCommand.java",
            "dto/BrandResponse.java",
            "dto/BrandSearchQuery.java",
            "mapper/BrandMapper.java",
            "repository/BrandRepository.java",
            "service/BrandService.java",
            "service/DefaultBrandService.java");

    private static final List<String> REQUIRED_BRAND_TEST_FILES = List.of(
            "api/BrandControllerTest.java",
            "domain/BrandTest.java",
            "dto/BrandDtoTest.java",
            "mapper/BrandMapperTest.java",
            "repository/BrandRepositoryTest.java",
            "service/DefaultBrandServiceTest.java");

    @Test
    void should_placeBrandImplementationUnderBrandPackage() throws IOException {
        assertThat(BRAND_ROOT).isDirectory();

        for (String relativePath : REQUIRED_BRAND_MAIN_FILES) {
            Path file = BRAND_ROOT.resolve(relativePath);
            assertThat(file)
                    .as("Brand implementation file must exist under brand: %s", relativePath)
                    .exists()
                    .isRegularFile();

            String source = Files.readString(file, StandardCharsets.UTF_8);
            assertThat(source)
                    .as("File %s must declare package under com.ikal.ops.brand", relativePath)
                    .contains("package com.ikal.ops.brand.")
                    .doesNotContain("package com.ikal.ops.organization.");
        }
    }

    @Test
    void should_haveExactlyOneBrandDeclarationOwnedByBrandDomain() throws IOException {
        Path expected = BRAND_ROOT.resolve("domain").resolve("Brand.java").normalize();
        List<Path> declarations;
        try (Stream<Path> paths = Files.walk(MODULE_ROOT)) {
            declarations = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(BrandModulePlacementTest::declaresBrand)
                    .map(Path::normalize)
                    .toList();
        }

        assertThat(declarations)
                .as("Brand must have one declaration owned by com.ikal.ops.brand.domain")
                .containsExactly(expected);
    }

    @Test
    void should_notHostBrandImplementationUnderOrganization() throws IOException {
        assertThat(ORGANIZATION_ROOT).isDirectory();

        List<String> forbiddenNames = List.of(
                "Brand.java",
                "BrandType.java",
                "BrandStatus.java",
                "BrandPositioning.java",
                "BrandService.java",
                "DefaultBrandService.java",
                "BrandRepository.java",
                "BrandMapper.java",
                "CreateBrandCommand.java",
                "CreateBrandRequest.java",
                "UpdateBrandCommand.java",
                "UpdateBrandRequest.java",
                "BrandResponse.java",
                "BrandSearchQuery.java",
                "BrandSearchRequest.java");

        try (Stream<Path> paths = Files.walk(ORGANIZATION_ROOT)) {
            List<String> found = paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(forbiddenNames::contains)
                    .sorted()
                    .toList();

            assertThat(found)
                    .as("organization must not host Brand implementation types (moved to brand)")
                    .isEmpty();
        }
    }

    @Test
    void should_keepBrandTestsUnderBrandTestPackage() {
        Path brandTestRoot = TEST_ROOT.resolve("brand");
        assertThat(brandTestRoot).isDirectory();

        for (String relativePath : REQUIRED_BRAND_TEST_FILES) {
            assertThat(brandTestRoot.resolve(relativePath))
                    .as("Brand test must live under test brand package: %s", relativePath)
                    .exists()
                    .isRegularFile();
        }

        Path organizationTestRoot = TEST_ROOT.resolve("organization");
        if (Files.isDirectory(organizationTestRoot)) {
            for (String relativePath : REQUIRED_BRAND_TEST_FILES) {
                assertThat(organizationTestRoot.resolve(relativePath))
                        .as("Brand test must not remain under organization tests: %s", relativePath)
                        .doesNotExist();
            }
        }
    }

    @Test
    void should_declareBrandDomainPackageAndEntityMapping() throws IOException {
        Path entity = BRAND_ROOT.resolve("domain").resolve("Brand.java");
        String source = Files.readString(entity, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("package com.ikal.ops.brand.domain;")
                .contains("class Brand")
                .contains("@Table(name = \"brands\")");

        Path service = BRAND_ROOT.resolve("service").resolve("DefaultBrandService.java");
        String serviceSource = Files.readString(service, StandardCharsets.UTF_8);
        assertThat(serviceSource)
                .contains("package com.ikal.ops.brand.service;")
                .contains("class DefaultBrandService")
                .contains("implements BrandService");
    }

    @Test
    void should_documentBrandMoveFromOrganizationToBrand() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String moduleDoc = Files.readString(MODULE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Brand module placement")
                .contains("**Move Brand implementation from `organization` to `brand`.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("com.ikal.ops.brand")
                .contains("forbidden host")
                .contains("com.ikal.ops.organization")
                .contains("brandservice")
                .contains("brandrepository")
                .contains("never be hard-coded");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("move brand implementation from `organization` to `brand`");

        assertThat(moduleDoc)
                .contains("## Brand placement")
                .contains("**Move Brand implementation from `organization` to `brand`.**");
    }

    @Test
    void should_includeBrandPlacementInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("keeps brand implementation under `brand`")
                .contains("**move brand implementation from `organization` to `brand`**");
    }

    @Test
    void should_exposeStandardBrandModuleSubpackages() {
        for (String subpackage : List.of("api", "domain", "dto", "event", "mapper", "repository", "service")) {
            assertThat(BRAND_ROOT.resolve(subpackage))
                    .as("brand module must keep standard subpackage '%s'", subpackage)
                    .isDirectory();
        }
    }

    @Test
    void should_notHardCodeBrandPortfolioNamesInBrandDomainEnums() throws IOException {
        // BrandType/Status/Positioning may classify brands; they must not encode portfolio names.
        for (String enumFile : List.of("BrandType.java", "BrandStatus.java", "BrandPositioning.java")) {
            Path path = BRAND_ROOT.resolve("domain").resolve(enumFile);
            String source = Files.readString(path, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
            assertThat(source)
                    .as("%s must not hard-code current or obsolete brand portfolio names", enumFile)
                    .doesNotContain("shhala")
                    .doesNotContain("sh'hala")
                    .doesNotContain("shabab")
                    .doesNotContain("cheesypal")
                    .doesNotContain("luqma")
                    .doesNotContain("lastapas")
                    .doesNotContain("papel")
                    .doesNotContain("tillit");
        }
    }

    private static boolean declaresBrand(Path path) {
        try {
            String source = Files.readString(path, StandardCharsets.UTF_8);
            return source.matches("(?s).*\\b(class|record)\\s+Brand\\b.*");
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect " + path, exception);
        }
    }
}
