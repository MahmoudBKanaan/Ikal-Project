package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.validation.ArabicSafeStringUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add reusable Arabic-safe string validation utilities.
 *
 * <p>SKB §8.7 — bilingual AR/EN validation utilities for the backend.
 */
@Tag("unit")
class ArabicSafeStringUtilitiesTest {

    private static final Path UTILS = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "ArabicSafeStringUtils.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentArabicSafeStringUtilities() throws IOException {
        String utils = Files.readString(UTILS, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(utils)
                .contains("Add reusable Arabic-safe string validation utilities")
                .contains("codePointLength")
                .contains("normalizeWhitespace")
                .contains("containsDangerousMarkup")
                .contains("isValidArabicSafePlainText")
                .contains("containsArabicScript");

        assertThat(standards)
                .contains("### Arabic-safe string utilities (mandatory)")
                .contains("**Add reusable Arabic-safe string validation utilities.**")
                .contains("ArabicSafeStringUtils");
    }

    @Test
    void should_provideReusableUtilitiesThatAllowArabic() {
        assertThat(ArabicSafeStringUtils.isValidArabicSafePlainText("كبسة")).isTrue();
        assertThat(ArabicSafeStringUtils.codePointLength("كبسة")).isEqualTo(4);
        assertThat(ArabicSafeStringUtils.normalizeWhitespace("  كبسة  ")).isEqualTo("كبسة");
    }
}
