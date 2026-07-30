package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add tests rejecting control characters and unsafe HTML where not allowed.
 *
 * <p>SKB §8.7 — plain-text fields must reject controls and dangerous HTML/script.
 */
@Tag("unit")
class ControlCharactersAndUnsafeHtmlRejectionTestsGuardTest {

    private static final Path CONTROL_RULES = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "TextControlCharacterRules.java");
    private static final Path DANGEROUS_HTML = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "DangerousHtmlDetection.java");
    private static final Path REJECTION_TEST = Path.of(
            "src",
            "test",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "validation",
            "ControlCharactersAndUnsafeHtmlRejectionTest.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentAndShipTestsRejectingControlsAndUnsafeHtml() throws IOException {
        String controlRules = Files.readString(CONTROL_RULES, StandardCharsets.UTF_8);
        String dangerousHtml = Files.readString(DANGEROUS_HTML, StandardCharsets.UTF_8);
        String rejectionTest = Files.readString(REJECTION_TEST, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(controlRules)
                .contains("rejecting control characters")
                .contains("hasNoControlCharacters")
                .contains("isDisallowedControl");

        assertThat(dangerousHtml)
                .contains("Reject dangerous HTML/script content on plain-text fields")
                .contains("containsDangerousHtml")
                .contains("<\\\\s*script\\\\b");

        assertThat(rejectionTest)
                .contains("Add tests rejecting control characters and unsafe HTML where not allowed")
                .contains("rejectsAsciiControlCharactersInPlainText")
                .contains("rejectsScriptTagsAndClosuresOnPlainText")
                .contains("rejectsDangerousUriSchemesOnPlainText")
                .contains("rejectsUnsafeHtmlViaBeanValidationAndArabicSafeUtils")
                .contains("trustedRichText_sanitizesUnsafeHtmlRatherThanAcceptingRawXss")
                .contains("@NoControlCharacters")
                .contains("@ArabicSafeText")
                .contains("DangerousHtmlDetection")
                .contains("RichTextSanitizer");

        assertThat(standards)
                .contains(
                        "### Tests rejecting control characters and unsafe HTML where not allowed (mandatory)")
                .contains(
                        "**Add tests rejecting control characters and unsafe HTML where not allowed.**")
                .contains("ControlCharactersAndUnsafeHtmlRejectionTest");
    }
}
