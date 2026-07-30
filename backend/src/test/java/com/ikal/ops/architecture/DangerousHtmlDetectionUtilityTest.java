package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.validation.ArabicSafeStringUtils;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add reusable dangerous HTML/script detection utility.
 *
 * <p>SKB §8.7 — Reject dangerous HTML/script content on plain-text fields.
 */
@Tag("unit")
class DangerousHtmlDetectionUtilityTest {

    private static final Path UTILITY = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "DangerousHtmlDetection.java");
    private static final Path ARABIC_UTILS = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "ArabicSafeStringUtils.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");

    @Test
    void should_documentDangerousHtmlDetectionUtility() throws IOException {
        String utility = Files.readString(UTILITY, StandardCharsets.UTF_8);
        String arabicUtils = Files.readString(ARABIC_UTILS, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(utility)
                .contains("Add reusable dangerous HTML/script detection utility")
                .contains("containsDangerousHtml")
                .contains("isSafeFromDangerousHtml")
                .contains("findFirstDangerousMatch")
                .contains("ThreatCategory")
                .contains("script")
                .contains("javascript");

        assertThat(arabicUtils)
                .contains("DangerousHtmlDetection.containsDangerousHtml")
                .contains("containsDangerousMarkup");

        assertThat(standards)
                .contains("### Dangerous HTML/script detection utility (mandatory)")
                .contains("**Add reusable dangerous HTML/script detection utility.**")
                .contains("DangerousHtmlDetection.containsDangerousHtml");

        assertThat(readme).contains("DangerousHtmlDetection");
    }

    @Test
    void should_exposeReusableDetectionApiWithoutRejectingArabic() {
        assertThat(DangerousHtmlDetection.containsDangerousHtml("كبسة لذيذة")).isFalse();
        assertThat(DangerousHtmlDetection.containsDangerousHtml("<script>x</script>")).isTrue();
        assertThat(ArabicSafeStringUtils.containsDangerousMarkup("javascript:x"))
                .isEqualTo(DangerousHtmlDetection.containsDangerousHtml("javascript:x"));
    }
}
