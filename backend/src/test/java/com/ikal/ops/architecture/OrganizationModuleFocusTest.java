package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: keep {@code organization} focused on IkalCompany, departments,
 * cost centres, and other company-level organization concepts.
 */
@Tag("unit")
class OrganizationModuleFocusTest {

    private static final Path ORGANIZATION_ROOT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "organization");
    private static final Path MAIN_JAVA_ROOT = Path.of("src", "main", "java");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULE_DOC = Path.of("docs", "modules", "organization.md");

    /** Domain types allowed under organization.domain (company-level only). */
    private static final Set<String> ALLOWED_DOMAIN_TYPES = Set.of(
            "IkalCompany.java",
            "CompanyStatus.java",
            "Department.java",
            "CostCenter.java",
            "OrganizationalStatus.java");

    /**
     * Simple type-name prefixes that must never appear as organization domain/service/repository
     * types (belong in brand / legalentity / outlet / kitchen).
     */
    private static final List<String> FORBIDDEN_TYPE_PREFIXES = List.of(
            "Brand",
            "LegalEntity",
            "Outlet",
            "Kitchen",
            "BrandKitchen",
            "Certificate");

    @Test
    void should_keepIkalCompanyUnderOrganizationDomain() throws IOException {
        Path ikalCompany = ORGANIZATION_ROOT.resolve("domain").resolve("IkalCompany.java");
        Path companyStatus = ORGANIZATION_ROOT.resolve("domain").resolve("CompanyStatus.java");

        assertThat(ikalCompany)
                .as("IkalCompany must live under organization.domain")
                .exists()
                .isRegularFile();
        assertThat(companyStatus)
                .as("CompanyStatus must live under organization.domain as company-level concept")
                .exists()
                .isRegularFile();

        assertThat(Files.readString(ikalCompany, StandardCharsets.UTF_8))
                .contains("package com.ikal.ops.organization.domain;")
                .contains("class IkalCompany");
    }

    @Test
    void should_notDeclareOrDuplicateIkalCompanyOutsideOrganization() throws IOException {
        Path expected = ORGANIZATION_ROOT.resolve("domain").resolve("IkalCompany.java").normalize();
        List<Path> declarations;
        try (Stream<Path> paths = Files.walk(MAIN_JAVA_ROOT)) {
            declarations = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(path -> declaresIkalCompany(path))
                    .map(Path::normalize)
                    .toList();
        }

        assertThat(declarations)
                .as("IkalCompany must have one declaration owned by organization.domain")
                .containsExactly(expected);
    }

    @Test
    void should_limitOrganizationDomainToCompanyLevelTypesOnly() throws IOException {
        Path domainDir = ORGANIZATION_ROOT.resolve("domain");
        assertThat(domainDir).isDirectory();

        List<String> domainJavaFiles;
        try (Stream<Path> paths = Files.list(domainDir)) {
            domainJavaFiles = paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".java"))
                    .sorted()
                    .toList();
        }

        assertThat(domainJavaFiles)
                .as("organization.domain must only contain company-level types")
                .isNotEmpty()
                .allMatch(ALLOWED_DOMAIN_TYPES::contains);

        assertThat(domainJavaFiles)
                .as("organization.domain must include company, department, and cost-centre types")
                .containsExactlyInAnyOrderElementsOf(ALLOWED_DOMAIN_TYPES);
    }

    @Test
    void should_forbidBrandLegalEntityOutletKitchenTypesInOrganizationPackage() throws IOException {
        assertThat(ORGANIZATION_ROOT).isDirectory();

        List<String> forbiddenFiles;
        try (Stream<Path> paths = Files.walk(ORGANIZATION_ROOT)) {
            forbiddenFiles = paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".java"))
                    .filter(this::isForbiddenOrganizationTypeName)
                    .sorted()
                    .toList();
        }

        assertThat(forbiddenFiles)
                .as("organization must not host brand/legalentity/outlet/kitchen type files")
                .isEmpty();
    }

    @Test
    void should_keepOrganizationApiAndServiceCompanyFocused() throws IOException {
        Path controller = ORGANIZATION_ROOT.resolve("api").resolve("OrganizationController.java");
        Path service = ORGANIZATION_ROOT.resolve("service").resolve("OrganizationService.java");
        Path repository = ORGANIZATION_ROOT.resolve("repository").resolve("IkalCompanyRepository.java");

        assertThat(controller).exists().isRegularFile();
        assertThat(service).exists().isRegularFile();
        assertThat(repository).exists().isRegularFile();

        String controllerSource = Files.readString(controller, StandardCharsets.UTF_8);
        String serviceSource = Files.readString(service, StandardCharsets.UTF_8);

        assertThat(controllerSource)
                .as("OrganizationController must expose company-level company API")
                .contains("/api/v1/ikal/company")
                .contains("CompanyResponse");

        assertThat(serviceSource)
                .as("OrganizationService must be company/department/cost-center oriented")
                .contains("CompanyResponse")
                .contains("getCompany")
                .contains("DepartmentResponse")
                .contains("CostCenterResponse");

        // Must not re-home brand or legal-entity APIs under organization controller/service.
        assertThat(controllerSource)
                .doesNotContain("BrandResponse")
                .doesNotContain("LegalEntityResponse")
                .doesNotContain("CreateBrand")
                .doesNotContain("CreateLegalEntity");
        assertThat(serviceSource)
                .doesNotContain("BrandResponse")
                .doesNotContain("LegalEntityResponse")
                .doesNotContain("CreateBrand")
                .doesNotContain("CreateLegalEntity");
    }

    @Test
    void should_onlyAllowCompanyLevelDtoNamesInOrganizationDtoPackage() throws IOException {
        Path dtoDir = ORGANIZATION_ROOT.resolve("dto");
        assertThat(dtoDir).isDirectory();

        List<String> dtoFiles;
        try (Stream<Path> paths = Files.list(dtoDir)) {
            dtoFiles = paths
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".java"))
                    .sorted()
                    .toList();
        }

        assertThat(dtoFiles).isNotEmpty();

        for (String dtoFile : dtoFiles) {
            assertThat(isForbiddenOrganizationTypeName(dtoFile))
                    .as("organization.dto must not include brand/LE/outlet/kitchen DTO '%s'", dtoFile)
                    .isFalse();
            assertThat(dtoFile)
                    .as("organization DTOs must be company, department, or cost-center oriented: %s", dtoFile)
                    .satisfiesAnyOf(
                            name -> assertThat(name).contains("Company"),
                            name -> assertThat(name).contains("Department"),
                            name -> assertThat(name).contains("CostCenter"));
        }
    }

    @Test
    void should_documentOrganizationCompanyFocusInArchitectureDocs() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String moduleDoc = Files.readString(MODULE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Organization module focus")
                .contains("**Keep `organization` focused on IkalCompany and company-level organization concepts only.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("company-level organization concepts only")
                .contains("ikalcompany")
                .contains("out of scope")
                .contains("brand")
                .contains("legalentity")
                .contains("outlet")
                .contains("kitchen");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("keep `organization` focused on ikalcompany and company-level organization concepts only");

        assertThat(moduleDoc)
                .contains("## Organization package focus")
                .contains("**Keep `organization` focused on IkalCompany and company-level organization concepts only.**");
    }

    @Test
    void should_includeOrganizationFocusInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("keeps `organization` focused on ikalcompany and company-level organization concepts only")
                .contains("**keep `organization` focused on ikalcompany and company-level organization concepts only.**");
    }

    private boolean isForbiddenOrganizationTypeName(String fileName) {
        String simpleName = fileName.endsWith(".java") ? fileName.substring(0, fileName.length() - 5) : fileName;
        // Allow package-info
        if ("package-info".equals(simpleName)) {
            return false;
        }
        for (String prefix : FORBIDDEN_TYPE_PREFIXES) {
            if (simpleName.equals(prefix) || simpleName.startsWith(prefix)) {
                // Certificate alone is LE-side; company package must not define certificate domain types.
                return true;
            }
        }
        return false;
    }

    private static boolean declaresIkalCompany(Path source) {
        try {
            String text = Files.readString(source, StandardCharsets.UTF_8);
            return text.matches("(?s).*\\b(class|record|interface|enum)\\s+IkalCompany\\b.*");
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to inspect " + source, exception);
        }
    }
}
