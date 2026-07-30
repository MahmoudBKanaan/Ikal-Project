package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.search.ArabicSearchNormalizationService;
import com.ikal.ops.common.search.DefaultArabicSearchNormalizationService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

/**
 * Guards SKB rule: Add reusable Arabic search normalization service.
 *
 * <p>SKB §8.6 — normalize for search only; store original separately.
 */
@Tag("unit")
class ArabicSearchNormalizationServiceTest {

    private static final Path SERVICE_IFACE = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "search",
            "ArabicSearchNormalizationService.java");
    private static final Path SERVICE_IMPL = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "search",
            "DefaultArabicSearchNormalizationService.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentArabicSearchNormalizationService() throws IOException {
        String iface = Files.readString(SERVICE_IFACE, StandardCharsets.UTF_8);
        String impl = Files.readString(SERVICE_IMPL, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(iface)
                .contains("Add reusable Arabic search normalization service")
                .contains("normalizeForSearch")
                .contains("normalizeForPhoneOrOrderSearch");

        assertThat(impl)
                .contains("Add reusable Arabic search normalization service")
                .contains("@Service")
                .contains("ArabicSearchNormalizer")
                .contains("normalizeForSearch");

        String normalizer = Files.readString(
                Path.of(
                        "src",
                        "main",
                        "java",
                        "com",
                        "ikal",
                        "ops",
                        "common",
                        "search",
                        "ArabicSearchNormalizer.java"),
                StandardCharsets.UTF_8);
        assertThat(normalizer)
                .contains("TATWEEL")
                .contains("Add normalized search columns where SKB v3 requires Arabic search");

        assertThat(standards)
                .contains("### Arabic search normalization service (mandatory)")
                .contains("**Add reusable Arabic search normalization service.**")
                .contains("normalized_search_text");
    }

    @Test
    void should_registerDefaultImplementationAsSpringService() {
        assertThat(DefaultArabicSearchNormalizationService.class.isAnnotationPresent(Service.class))
                .isTrue();
        assertThat(ArabicSearchNormalizationService.class.isInterface()).isTrue();
    }

    @Test
    void should_normalizeSearchWithoutChangingCallerOriginal() {
        ArabicSearchNormalizationService service = new DefaultArabicSearchNormalizationService();
        String original = "أَحْمَدْ";
        String copy = original;

        String normalized = service.normalizeForSearch(original);

        assertThat(original).isEqualTo(copy);
        assertThat(normalized).isEqualTo("احمد");
        assertThat(normalized).isNotEqualTo(original);
    }
}
