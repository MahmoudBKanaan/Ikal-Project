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
 * Guards SKB rule: implement Kitchen and BrandKitchen under {@code kitchen}.
 */
@Tag("unit")
class KitchenModuleImplementationTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path KITCHEN_ROOT = MODULE_ROOT.resolve("kitchen");
    private static final Path ORGANIZATION_ROOT = MODULE_ROOT.resolve("organization");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path MODULE_DOC = Path.of("docs", "modules", "organization.md");
    private static final Path DEV_DATASET = Path.of("scripts", "dev", "seed-dev-dataset.sql");

    private static final List<String> REQUIRED_MAIN_FILES = List.of(
            "api/KitchenController.java",
            "domain/Kitchen.java",
            "domain/KitchenType.java",
            "domain/KitchenStatus.java",
            "domain/BrandKitchen.java",
            "domain/BrandKitchenStatus.java",
            "dto/CreateKitchenCommand.java",
            "dto/UpdateKitchenCommand.java",
            "dto/KitchenResponse.java",
            "dto/CreateBrandKitchenCommand.java",
            "dto/CreateBrandKitchenRequest.java",
            "dto/UpdateBrandKitchenCommand.java",
            "dto/UpdateBrandKitchenRequest.java",
            "dto/BrandKitchenResponse.java",
            "mapper/KitchenMapper.java",
            "repository/KitchenRepository.java",
            "repository/BrandKitchenRepository.java",
            "service/KitchenService.java",
            "service/DefaultKitchenService.java");

    @Test
    void should_implementKitchenAndBrandKitchenUnderKitchenPackage() throws IOException {
        assertThat(KITCHEN_ROOT).isDirectory();
        for (String relativePath : REQUIRED_MAIN_FILES) {
            Path file = KITCHEN_ROOT.resolve(relativePath);
            assertThat(file)
                    .as("Kitchen implementation must exist under kitchen: %s", relativePath)
                    .exists()
                    .isRegularFile();
            assertThat(Files.readString(file, StandardCharsets.UTF_8))
                    .contains("package com.ikal.ops.kitchen.")
                    .doesNotContain("package com.ikal.ops.organization.");
        }
    }

    @Test
    void should_haveExactlyOneKitchenDeclarationOwnedByKitchenDomain() throws IOException {
        Path expected = KITCHEN_ROOT.resolve("domain").resolve("Kitchen.java").normalize();
        List<Path> declarations;
        try (Stream<Path> paths = Files.walk(MODULE_ROOT)) {
            declarations = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(KitchenModuleImplementationTest::declaresKitchen)
                    .map(Path::normalize)
                    .toList();
        }

        assertThat(declarations)
                .as("Kitchen must have one declaration owned by com.ikal.ops.kitchen.domain")
                .containsExactly(expected);
    }

    @Test
    void should_notHostKitchenImplementationUnderOrganization() {
        assertThat(ORGANIZATION_ROOT.resolve("domain").resolve("Kitchen.java")).doesNotExist();
        assertThat(ORGANIZATION_ROOT.resolve("domain").resolve("BrandKitchen.java")).doesNotExist();
        assertThat(ORGANIZATION_ROOT.resolve("service").resolve("DefaultKitchenService.java")).doesNotExist();
    }

    @Test
    void should_declareKitchenAndBrandKitchenEntityTables() throws IOException {
        String kitchen = Files.readString(KITCHEN_ROOT.resolve("domain").resolve("Kitchen.java"), StandardCharsets.UTF_8);
        String brandKitchen =
                Files.readString(KITCHEN_ROOT.resolve("domain").resolve("BrandKitchen.java"), StandardCharsets.UTF_8);

        assertThat(kitchen)
                .contains("@Table(name = \"kitchens\")")
                .contains("outletId")
                .contains("KitchenType")
                .contains("capacityLevel");
        assertThat(brandKitchen)
                .contains("@Table(")
                .contains("name = \"brand_kitchens\"")
                .contains("uq_brand_kitchens_brand_kitchen")
                .contains("brandId")
                .contains("kitchenId")
                .contains("BrandKitchenStatus");
    }

    @Test
    void should_defineSkbKitchenTypeValues() throws IOException {
        String source = Files.readString(KITCHEN_ROOT.resolve("domain").resolve("KitchenType.java"), StandardCharsets.UTF_8);
        assertThat(source)
                .contains("BRAND_KITCHEN")
                .contains("SHARED_KITCHEN")
                .contains("CLOUD_KITCHEN")
                .contains("PREP_KITCHEN");
    }

    @Test
    void should_seedOnlySupportedKitchenTypesAndRepairExistingRows() throws IOException {
        String seed = Files.readString(DEV_DATASET, StandardCharsets.UTF_8);
        assertThat(seed)
                .doesNotContain("OUTLET_KITCHEN")
                .contains("'BRAND_KITCHEN'")
                .contains("kitchen_type = EXCLUDED.kitchen_type");
    }

    @Test
    void should_exposeStandardKitchenModuleSubpackages() {
        for (String subpackage : List.of("api", "domain", "dto", "event", "mapper", "repository", "service")) {
            assertThat(KITCHEN_ROOT.resolve(subpackage)).isDirectory();
        }
    }

    @Test
    void should_documentKitchenImplementationUnderKitchenModule() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String moduleDoc = Files.readString(MODULE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Kitchen module implementation")
                .contains("**Implement Kitchen and BrandKitchen under `kitchen`.**");

        assertThat(alignment.toLowerCase(Locale.ROOT))
                .contains("com.ikal.ops.kitchen")
                .contains("brandkitchen")
                .contains("brand–kitchen")
                .contains("routing");

        assertThat(moduleDoc)
                .contains("## Kitchen implementation")
                .contains("**Implement Kitchen and BrandKitchen under `kitchen`.**");
    }

    @Test
    void should_includeKitchenImplementationInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        assertThat(alignment)
                .contains("implements kitchen and brandkitchen under `kitchen`")
                .contains("**implement kitchen and brandkitchen under `kitchen`.**");
    }

    private static boolean declaresKitchen(Path path) {
        try {
            String source = Files.readString(path, StandardCharsets.UTF_8);
            return source.matches("(?s).*\\b(class|record)\\s+Kitchen\\b.*");
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect " + path, exception);
        }
    }
}
