package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class UserFacingArabicIoTestCoverageTest {
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");
    private static final Set<String> USER_FACING_MODULES = Set.of(
            "brand", "complaint", "content", "customer", "hr", "kitchen", "legalentity",
            "menu", "notification", "order", "organization", "outlet", "product",
            "recruitment", "security");
    private static final List<String> ARABIC_COVERAGE_NAMES = List.of(
            "arabic", "bilingual", "locale", "rtl", "mixed", "unicode");
    private static final List<String> BILINGUAL_ASSERTION_FIELDS = List.of(
            "nameAr", "titleAr", "descriptionAr", "contentAr", "bodyAr", "messageAr",
            "requirementsAr", "fullNameAr", "legalNameAr", "itemNameAr", "modifierNameAr");

    @Test
    void everyUserFacingModuleHasArabicInputOrOutputTests() throws Exception {
        List<String> missing = new ArrayList<>();
        for (String module : USER_FACING_MODULES) {
            Path moduleTests = TEST.resolve(module);
            if (!hasArabicIoCoverage(moduleTests)) {
                missing.add(module + " requires Arabic input/output coverage");
            }
        }

        assertThat(missing)
                .as("all user-facing modules must preserve or return Arabic correctly")
                .isEmpty();
    }

    @Test
    void sharedArabicApiTestsCoverLocaleValidationAndMixedScriptInput() throws Exception {
        String validation = Files.readString(TEST.resolve(Path.of(
                "common", "api", "ArabicValidationAcrossModulesApiTest.java")),
                StandardCharsets.UTF_8);
        String mixedInput = Files.readString(TEST.resolve(Path.of(
                "common", "validation", "MixedArabicEnglishInputAcrossModulesTest.java")),
                StandardCharsets.UTF_8);

        assertThat(validation)
                .contains("Accept-Language", "meta.locale", "meta.direction", "RTL")
                .contains("CreateCustomerComplaintRequest", "PublicJobApplicationRequest",
                        "CreateEmployeeRequest");
        assertThat(mixedInput)
                .contains("CreateCustomerComplaintRequest", "PublicContactMessageRequest",
                        "PublicJobApplicationRequest", "CreateEmployeeRequest")
                .contains("isEqualTo");
    }

    private static boolean hasArabicIoCoverage(Path moduleTests) throws Exception {
        if (!Files.isDirectory(moduleTests)) {
            return false;
        }
        try (var tests = Files.walk(moduleTests)) {
            for (Path test : tests.filter(path -> path.toString().endsWith("Test.java")).toList()) {
                String filename = test.getFileName().toString().toLowerCase();
                if (ARABIC_COVERAGE_NAMES.stream().anyMatch(filename::contains)) {
                    return true;
                }
                String source = Files.readString(test, StandardCharsets.UTF_8);
                if ((source.contains("assertThat") || source.contains("jsonPath"))
                        && BILINGUAL_ASSERTION_FIELDS.stream().anyMatch(source::contains)) {
                    return true;
                }
            }
        }
        return false;
    }
}
