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
 * Guards SKB v3 organization module split: brand, legalentity, outlet, and kitchen
 * responsibilities must not remain nested under organization.
 */
@Tag("unit")
class OrganizationModuleSplitTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULE_DOC = Path.of("docs", "modules", "organization.md");

    private static final List<String> SPLIT_MODULES =
            List.of("organization", "legalentity", "brand", "outlet", "kitchen");

    private static final List<String> STANDARD_SUBPACKAGES =
            List.of("api", "domain", "dto", "event", "mapper", "repository", "service");

    @Test
    void should_haveSkbAlignedOrganizationFamilyPackages() {
        for (String module : SPLIT_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("SKB-aligned module package '%s' must exist", module)
                    .isDirectory();
            for (String sub : STANDARD_SUBPACKAGES) {
                assertThat(modulePath.resolve(sub))
                        .as("Module '%s' must keep standard subpackage '%s'", module, sub)
                        .isDirectory();
            }
        }
    }

    @Test
    void should_placeBrandTypesUnderBrandModuleNotOrganization() throws IOException {
        Path brandEntity = MODULE_ROOT.resolve("brand").resolve("domain").resolve("Brand.java");
        Path brandService = MODULE_ROOT.resolve("brand").resolve("service").resolve("DefaultBrandService.java");
        Path brandRepository = MODULE_ROOT.resolve("brand").resolve("repository").resolve("BrandRepository.java");

        assertThat(brandEntity).exists().isRegularFile();
        assertThat(brandService).exists().isRegularFile();
        assertThat(brandRepository).exists().isRegularFile();

        assertThat(Files.readString(brandEntity, StandardCharsets.UTF_8))
                .contains("package com.ikal.ops.brand.domain;");

        assertThat(MODULE_ROOT.resolve("organization").resolve("domain").resolve("Brand.java"))
                .as("Brand entity must not remain under organization.domain")
                .doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("service").resolve("DefaultBrandService.java"))
                .as("Brand service must not remain under organization.service")
                .doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("repository").resolve("BrandRepository.java"))
                .as("Brand repository must not remain under organization.repository")
                .doesNotExist();
    }

    @Test
    void should_placeLegalEntityTypesUnderLegalentityModuleNotOrganization() throws IOException {
        Path leEntity = MODULE_ROOT.resolve("legalentity").resolve("domain").resolve("LegalEntity.java");
        Path leService =
                MODULE_ROOT.resolve("legalentity").resolve("service").resolve("DefaultLegalEntityService.java");
        Path leRepository =
                MODULE_ROOT.resolve("legalentity").resolve("repository").resolve("LegalEntityRepository.java");
        Path certificate =
                MODULE_ROOT.resolve("legalentity").resolve("domain").resolve("LegalEntityCertificate.java");

        assertThat(leEntity).exists().isRegularFile();
        assertThat(leService).exists().isRegularFile();
        assertThat(leRepository).exists().isRegularFile();
        assertThat(certificate).exists().isRegularFile();

        assertThat(Files.readString(leEntity, StandardCharsets.UTF_8))
                .contains("package com.ikal.ops.legalentity.domain;");

        assertThat(MODULE_ROOT.resolve("organization").resolve("domain").resolve("LegalEntity.java"))
                .as("LegalEntity must not remain under organization.domain")
                .doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("service").resolve("DefaultLegalEntityService.java"))
                .as("LegalEntity service must not remain under organization.service")
                .doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("repository").resolve("LegalEntityRepository.java"))
                .as("LegalEntity repository must not remain under organization.repository")
                .doesNotExist();
    }

    @Test
    void should_keepIkalCompanyUnderOrganizationOnly() throws IOException {
        Path company = MODULE_ROOT.resolve("organization").resolve("domain").resolve("IkalCompany.java");
        assertThat(company).exists().isRegularFile();
        assertThat(Files.readString(company, StandardCharsets.UTF_8))
                .contains("package com.ikal.ops.organization.domain;");

        assertThat(MODULE_ROOT.resolve("brand").resolve("domain").resolve("IkalCompany.java")).doesNotExist();
        assertThat(MODULE_ROOT.resolve("legalentity").resolve("domain").resolve("IkalCompany.java")).doesNotExist();
    }

    @Test
    void should_notHouseBrandOrLegalEntityTypesAnywhereUnderOrganizationTree() throws IOException {
        Path organizationRoot = MODULE_ROOT.resolve("organization");
        assertThat(organizationRoot).isDirectory();

        try (Stream<Path> paths = Files.walk(organizationRoot)) {
            List<String> bannedNames = paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.equals("Brand.java")
                            || name.equals("LegalEntity.java")
                            || name.equals("LegalEntityCertificate.java")
                            || name.equals("BrandService.java")
                            || name.equals("LegalEntityService.java")
                            || name.equals("DefaultBrandService.java")
                            || name.equals("DefaultLegalEntityService.java")
                            || name.equals("BrandRepository.java")
                            || name.equals("LegalEntityRepository.java")
                            || name.equals("BrandMapper.java")
                            || name.equals("LegalEntityMapper.java"))
                    .toList();

            assertThat(bannedNames)
                    .as("organization package must not contain split-out brand/legalentity types")
                    .isEmpty();
        }
    }

    @Test
    void should_documentOrganizationModuleSplitInArchitectureDocs() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String moduleDoc = Files.readString(MODULE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Organization module split (SKB-aligned)")
                .contains("**Split current organization responsibilities into SKB-aligned modules.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("organization")
                .contains("legalentity")
                .contains("brand")
                .contains("outlet")
                .contains("kitchen")
                .contains("do **not** keep `brand` or `legalentity` jpa entities under `com.ikal.ops.organization.domain`");

        assertThat(packageStructure)
                .contains("## Organization family (SKB-aligned split)")
                .contains("`organization`")
                .contains("`legalentity`")
                .contains("`brand`")
                .contains("`outlet`")
                .contains("`kitchen`");

        assertThat(moduleDoc.toLowerCase(Locale.ROOT))
                .contains("split current organization responsibilities into skb-aligned modules")
                .contains("organization")
                .contains("legalentity")
                .contains("brand")
                .contains("outlet")
                .contains("kitchen");
    }

    @Test
    void should_declareSplitInAlignedChangeChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("splits organization responsibilities")
                .contains("split current organization responsibilities into skb-aligned modules");
    }
}
