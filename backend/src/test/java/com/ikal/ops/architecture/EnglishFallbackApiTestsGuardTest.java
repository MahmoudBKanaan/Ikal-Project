package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add API tests for English fallback behavior.
 *
 * <p>SKB §15.6 — when Arabic catalog text is missing, API error messages fall back to English;
 * dedicated API tests must cover the wire format.
 */
@Tag("unit")
class EnglishFallbackApiTestsGuardTest {

    private static final Path MESSAGE_SERVICE =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "i18n", "MessageService.java");
    private static final Path ENGLISH_FALLBACK_API_TEST = Path.of(
            "src", "test", "java", "com", "ikal", "ops", "common", "api", "EnglishFallbackApiTest.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentAndShipApiTestsForEnglishFallbackBehavior() throws IOException {
        String messageService = Files.readString(MESSAGE_SERVICE, StandardCharsets.UTF_8);
        String apiTest = Files.readString(ENGLISH_FALLBACK_API_TEST, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(messageService)
                .contains("Add fallback-to-English behavior when Arabic message is missing")
                .contains("shouldFallbackToEnglish")
                .contains("Add API tests for English fallback behavior");

        assertThat(apiTest)
                .contains("Add API tests for English fallback behavior")
                .contains("fallsBackToEnglishWhenArabicMissing")
                .contains("Accept-Language")
                .contains("StaticMessageSource")
                .contains("doesNotOverrideWithEnglish")
                .contains("bothLocalesMissing_messageServiceReturnsStableCode")
                .contains("fallsBackToEnglishWhenArabicMissing")
                .contains("jsonPath(\"$.error.message\")")
                .contains("GlobalExceptionHandler");

        assertThat(standards)
                .contains("### API tests for English fallback behavior (mandatory)")
                .contains("**Add API tests for English fallback behavior.**")
                .contains("EnglishFallbackApiTest");
    }
}
