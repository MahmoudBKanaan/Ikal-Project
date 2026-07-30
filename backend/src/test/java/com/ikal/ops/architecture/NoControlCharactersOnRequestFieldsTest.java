package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.common.validation.TextControlCharacterRules;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add validation against control characters in request text fields where
 * appropriate.
 *
 * <p>SKB §8.7 — Reject control characters; do not reject Arabic characters.
 */
@Tag("unit")
class NoControlCharactersOnRequestFieldsTest {

    private static final Path RULES = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "TextControlCharacterRules.java");
    private static final Path ANNOTATION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "NoControlCharacters.java");
    private static final Path VALIDATOR = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "validation",
            "NoControlCharactersValidator.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path CREATE_BRAND = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "brand", "dto", "CreateBrandRequest.java");

    @Test
    void should_documentControlCharacterValidation() throws IOException {
        String rules = Files.readString(RULES, StandardCharsets.UTF_8);
        String annotation = Files.readString(ANNOTATION, StandardCharsets.UTF_8);
        String validator = Files.readString(VALIDATOR, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String createBrand = Files.readString(CREATE_BRAND, StandardCharsets.UTF_8);

        assertThat(rules)
                .contains("Add validation against control characters")
                .contains("containsDisallowedControlCharacter");

        assertThat(annotation)
                .contains("Add validation against control characters")
                .contains("@Constraint")
                .contains("NoControlCharactersValidator");

        assertThat(validator).contains("TextControlCharacterRules");

        assertThat(standards)
                .contains("## Request text validation (control characters)")
                .contains(
                        "**Add validation against control characters in request text fields where appropriate.**");

        assertThat(createBrand)
                .contains("@NoControlCharacters")
                .contains("nameEn")
                .contains("nameAr");
    }

    @Test
    void should_exposeNoControlCharactersAnnotationForRequestFields() {
        assertThat(NoControlCharacters.class.isAnnotation()).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("شركة")).isTrue();
        assertThat(TextControlCharacterRules.hasNoControlCharacters("x\ny")).isFalse();
    }
}
