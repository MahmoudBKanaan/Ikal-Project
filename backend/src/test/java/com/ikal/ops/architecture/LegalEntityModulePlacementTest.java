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
 * Guards SKB rule: LegalEntity implementation must live under {@code legalentity},
 * not under {@code organization}.
 */
@Tag("unit")
class LegalEntityModulePlacementTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST_ROOT = Path.of("src", "test", "java", "com", "ikal", "ops");
    private static final Path LEGALENTITY_ROOT = MODULE_ROOT.resolve("legalentity");
    private static final Path ORGANIZATION_ROOT = MODULE_ROOT.resolve("organization");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULE_DOC = Path.of("docs", "modules", "organization.md");

    private static final List<String> REQUIRED_LEGALENTITY_MAIN_FILES = List.of(
            "domain/LegalEntity.java",
            "domain/LegalEntityStatus.java",
            "domain/LegalEntityCertificate.java",
            "domain/LegalEntityCertificateStatus.java",
            "domain/CertificateType.java",
            "api/LegalEntityController.java",
            "dto/CreateLegalEntityCommand.java",
            "dto/UpdateLegalEntityCommand.java",
            "dto/LegalEntityResponse.java",
            "mapper/LegalEntityMapper.java",
            "repository/LegalEntityRepository.java",
            "repository/LegalEntityCertificateRepository.java",
            "service/LegalEntityService.java",
            "service/DefaultLegalEntityService.java");

    private static final List<String> REQUIRED_LEGALENTITY_TEST_FILES = List.of(
            "domain/LegalEntityTest.java",
            "domain/LegalEntityCertificateTest.java",
            "api/LegalEntityControllerTest.java",
            "dto/LegalEntityDtoTest.java",
            "mapper/LegalEntityMapperTest.java",
            "repository/LegalEntityRepositoryTest.java",
            "repository/LegalEntityCertificateRepositoryTest.java",
            "service/DefaultLegalEntityServiceTest.java");

    @Test
    void should_placeLegalEntityImplementationUnderLegalentityPackage() throws IOException {
        assertThat(LEGALENTITY_ROOT).isDirectory();

        for (String relativePath : REQUIRED_LEGALENTITY_MAIN_FILES) {
            Path file = LEGALENTITY_ROOT.resolve(relativePath);
            assertThat(file)
                    .as("LegalEntity implementation file must exist under legalentity: %s", relativePath)
                    .exists()
                    .isRegularFile();

            String source = Files.readString(file, StandardCharsets.UTF_8);
            String expectedPackagePrefix = "package com.ikal.ops.legalentity.";
            assertThat(source)
                    .as("File %s must declare package under com.ikal.ops.legalentity", relativePath)
                    .contains(expectedPackagePrefix)
                    .doesNotContain("package com.ikal.ops.organization.");
        }
    }

    @Test
    void should_haveExactlyOneLegalEntityDeclarationUnderLegalentityDomain() throws IOException {
        Path expected = LEGALENTITY_ROOT.resolve("domain").resolve("LegalEntity.java").normalize();
        List<Path> declarations;
        try (Stream<Path> paths = Files.walk(MODULE_ROOT)) {
            declarations = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(LegalEntityModulePlacementTest::declaresLegalEntity)
                    .map(Path::normalize)
                    .toList();
        }

        assertThat(declarations)
                .as("LegalEntity must have one declaration owned by legalentity.domain")
                .containsExactly(expected);
    }

    @Test
    void should_notHostLegalEntityImplementationUnderOrganization() throws IOException {
        assertThat(ORGANIZATION_ROOT).isDirectory();

        List<String> forbiddenNames = List.of(
                "LegalEntity.java",
                "LegalEntityStatus.java",
                "LegalEntityCertificate.java",
                "LegalEntityCertificateStatus.java",
                "CertificateType.java",
                "LegalEntityService.java",
                "DefaultLegalEntityService.java",
                "LegalEntityRepository.java",
                "LegalEntityCertificateRepository.java",
                "LegalEntityMapper.java",
                "CreateLegalEntityCommand.java",
                "CreateLegalEntityRequest.java",
                "UpdateLegalEntityCommand.java",
                "UpdateLegalEntityRequest.java",
                "LegalEntityResponse.java",
                "LegalEntitySearchQuery.java",
                "LegalEntitySearchRequest.java",
                "LegalEntityCertificateResponse.java",
                "AddCertificateCommand.java",
                "AddLegalEntityCertificateRequest.java");

        try (Stream<Path> paths = Files.walk(ORGANIZATION_ROOT)) {
            List<String> found = paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(forbiddenNames::contains)
                    .sorted()
                    .toList();

            assertThat(found)
                    .as("organization must not host LegalEntity implementation types (moved to legalentity)")
                    .isEmpty();
        }
    }

    @Test
    void should_keepLegalEntityTestsUnderLegalentityTestPackage() {
        Path legalentityTestRoot = TEST_ROOT.resolve("legalentity");
        assertThat(legalentityTestRoot).isDirectory();

        for (String relativePath : REQUIRED_LEGALENTITY_TEST_FILES) {
            assertThat(legalentityTestRoot.resolve(relativePath))
                    .as("LegalEntity test must live under test legalentity package: %s", relativePath)
                    .exists()
                    .isRegularFile();
        }

        Path organizationTestRoot = TEST_ROOT.resolve("organization");
        if (Files.isDirectory(organizationTestRoot)) {
            for (String relativePath : REQUIRED_LEGALENTITY_TEST_FILES) {
                assertThat(organizationTestRoot.resolve(relativePath))
                        .as("LegalEntity test must not remain under organization tests: %s", relativePath)
                        .doesNotExist();
            }
        }
    }

    @Test
    void should_declareLegalEntityDomainPackageAndEntityMapping() throws IOException {
        Path entity = LEGALENTITY_ROOT.resolve("domain").resolve("LegalEntity.java");
        String source = Files.readString(entity, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("package com.ikal.ops.legalentity.domain;")
                .contains("class LegalEntity")
                .contains("@Table(name = \"legal_entities\")");

        Path service = LEGALENTITY_ROOT.resolve("service").resolve("DefaultLegalEntityService.java");
        String serviceSource = Files.readString(service, StandardCharsets.UTF_8);
        assertThat(serviceSource)
                .contains("package com.ikal.ops.legalentity.service;")
                .contains("class DefaultLegalEntityService")
                .contains("implements LegalEntityService");
    }

    @Test
    void should_documentLegalEntityMoveFromOrganizationToLegalentity() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String moduleDoc = Files.readString(MODULE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## LegalEntity module placement")
                .contains("**Move LegalEntity implementation from `organization` to `legalentity`.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("com.ikal.ops.legalentity")
                .contains("forbidden host")
                .contains("com.ikal.ops.organization")
                .contains("legalentityservice")
                .contains("legalentityrepository");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("move legalentity implementation from `organization` to `legalentity`");

        assertThat(moduleDoc)
                .contains("## LegalEntity placement")
                .contains("**Move LegalEntity implementation from `organization` to `legalentity`.**");
    }

    @Test
    void should_includeLegalEntityPlacementInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("keeps legalentity implementation under `legalentity`")
                .contains("**move legalentity implementation from `organization` to `legalentity`**");
    }

    @Test
    void should_exposeStandardLegalentityModuleSubpackages() {
        for (String subpackage : List.of("api", "domain", "dto", "event", "mapper", "repository", "service")) {
            assertThat(LEGALENTITY_ROOT.resolve(subpackage))
                    .as("legalentity module must keep standard subpackage '%s'", subpackage)
                    .isDirectory();
        }
    }

    private static boolean declaresLegalEntity(Path source) {
        try {
            String text = Files.readString(source, StandardCharsets.UTF_8);
            return text.matches("(?s).*\\b(class|record|interface|enum)\\s+LegalEntity\\b.*");
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect " + source, exception);
        }
    }
}
