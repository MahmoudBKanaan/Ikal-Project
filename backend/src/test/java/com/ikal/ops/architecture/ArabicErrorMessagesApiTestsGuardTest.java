package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add API tests for Arabic error messages.
 *
 * <p>SKB §8.1 / §8.4 / §15.2 / §15.6 — failure envelopes must return Arabic error text; dedicated
 * API tests must cover the wire format.
 */
@Tag("unit")
class ArabicErrorMessagesApiTestsGuardTest {

    private static final Path API_ERROR =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiError.java");
    private static final Path ARABIC_ERROR_API_TEST = Path.of(
            "src", "test", "java", "com", "ikal", "ops", "common", "api", "ArabicErrorMessagesApiTest.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path MESSAGES_AR =
            Path.of("src", "main", "resources", "i18n", "messages_ar.properties");

    @Test
    void should_documentAndShipApiTestsForArabicErrorMessages() throws IOException {
        String apiError = Files.readString(API_ERROR, StandardCharsets.UTF_8);
        String apiTest = Files.readString(ARABIC_ERROR_API_TEST, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String messagesAr = Files.readString(MESSAGES_AR, StandardCharsets.UTF_8);

        assertThat(apiError)
                .contains("messageAr")
                .contains("hasArabicMessage")
                .contains("Add API tests for Arabic error messages");

        assertThat(apiTest)
                .contains("Add API tests for Arabic error messages")
                .contains("error.messageAr")
                .contains("error.message")
                .contains("Accept-Language")
                .contains("jsonPath(\"$.error.messageAr\")")
                .contains("jsonPath(\"$.error.message\")")
                .contains("messages_ar.properties")
                .contains("ResourceBundleMessageSource")
                .contains("assertArabicScript")
                .contains("englishAcceptLanguage_stillPopulatesMessageArWithArabicCatalogText");

        assertThat(standards)
                .contains("### API tests for Arabic error messages (mandatory)")
                .contains("**Add API tests for Arabic error messages.**")
                .contains("ArabicErrorMessagesApiTest");

        assertThat(messagesAr)
                .contains("error.validation.failed=")
                .contains("error.access.denied=")
                .contains("error.security.authentication_failed=")
                .contains("error.internal=");
    }
}
