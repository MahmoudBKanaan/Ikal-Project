package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation,
 * Arabic numerals, and mixed Arabic/English text.
 *
 * <p>SKB §8.7 — validation must not reject Arabic; dedicated tests must cover these content types.
 */
@Tag("unit")
class ArabicContentValidationTestsGuardTest {

    private static final Path ARABIC_SAFE_UTILS = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "ArabicSafeStringUtils.java");
    private static final Path CONTENT_VALIDATION_TEST = Path.of(
            "src",
            "test",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "validation",
            "ArabicContentValidationTest.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentAndShipValidationTestsForArabicContentCategories() throws IOException {
        String utils = Files.readString(ARABIC_SAFE_UTILS, StandardCharsets.UTF_8);
        String contentTest = Files.readString(CONTENT_VALIDATION_TEST, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(utils)
                .contains("Must <strong>not</strong> reject Arabic characters")
                .contains("Arabic numerals")
                .contains("isAllowedBilingualText")
                .contains("isValidArabicSafePlainText")
                .contains(
                        "Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation");

        assertThat(contentTest)
                .contains(
                        "Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation")
                .contains("Arabic numerals")
                .contains("mixed Arabic/English")
                .contains("acceptsArabicNames_personBrandAndProduct")
                .contains("acceptsArabicDescriptions_menuAndProductCopy")
                .contains("acceptsArabicAndCommonPunctuationInNamesAndDescriptions")
                .contains("acceptsArabicIndicNumerals")
                .contains("acceptsMixedArabicAndEnglishText")
                .contains("@ArabicSafeText")
                .contains("ArabicSafeStringUtils");

        assertThat(standards)
                .contains(
                        "### Validation tests for Arabic names, descriptions, punctuation, numerals, and mixed text (mandatory)")
                .contains(
                        "**Add validation tests for Arabic names, Arabic descriptions, Arabic punctuation, Arabic numerals, and mixed Arabic/English text.**")
                .contains("ArabicContentValidationTest");
    }
}
