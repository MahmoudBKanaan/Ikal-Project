package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.validation.ArabicSafeStringUtils;
import com.ikal.ops.common.validation.WhitespaceNormalization;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add reusable whitespace normalization utility.
 *
 * <p>SKB §8.7 — Normalize whitespace; preserve user-intended Arabic spelling.
 */
@Tag("unit")
class WhitespaceNormalizationUtilityTest {

    private static final Path UTILITY = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "WhitespaceNormalization.java");
    private static final Path ARABIC_UTILS = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "ArabicSafeStringUtils.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");

    @Test
    void should_documentWhitespaceNormalizationUtility() throws IOException {
        String utility = Files.readString(UTILITY, StandardCharsets.UTF_8);
        String arabicUtils = Files.readString(ARABIC_UTILS, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(utility)
                .contains("Add reusable whitespace normalization utility")
                .contains("collapse(")
                .contains("trim(")
                .contains("collapseHorizontal(")
                .contains("isBlank(")
                .contains("isWhitespaceCodePoint(");

        assertThat(arabicUtils)
                .contains("WhitespaceNormalization.collapse")
                .contains("normalizeWhitespace");

        assertThat(standards)
                .contains("### Whitespace normalization utility (mandatory)")
                .contains("**Add reusable whitespace normalization utility.**")
                .contains("WhitespaceNormalization.collapse");

        assertThat(readme).contains("WhitespaceNormalization");
    }

    @Test
    void should_exposeReusableWhitespaceApiAndPreserveArabic() {
        assertThat(WhitespaceNormalization.collapse("  لقمة  ")).isEqualTo("لقمة");
        assertThat(WhitespaceNormalization.collapse("مَرْحَباً  بكم")).isEqualTo("مَرْحَباً بكم");
        assertThat(ArabicSafeStringUtils.normalizeWhitespace("  a  b  "))
                .isEqualTo(WhitespaceNormalization.collapse("  a  b  "));
    }
}
