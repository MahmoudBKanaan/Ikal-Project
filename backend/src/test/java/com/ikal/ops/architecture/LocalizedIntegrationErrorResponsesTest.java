package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.IntegrationErrorLocalizer;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Guards SKB rule: Add localized integration error responses.
 *
 * <p>SKB §15.4 / §28 — integration errors use request locale via MessageService.
 */
@Tag("unit")
class LocalizedIntegrationErrorResponsesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "IntegrationErrorLocalizer.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "IntegrationException.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentLocalizedIntegrationErrorResponses() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Add localized integration error responses")
                .contains("IntegrationException")
                .contains("IntegrationErrorLocalizer")
                .contains("HttpStatus.BAD_GATEWAY");

        assertThat(localizer)
                .contains("Add localized integration error responses")
                .contains("integrationErrorMessage")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(exception)
                .contains("providerUnavailable")
                .contains("forMessageKey")
                .contains("generic")
                .contains("IntegrationFailureReason");

        assertThat(standards)
                .contains("### Localized integration error responses (mandatory)")
                .contains("**Add localized integration error responses.**")
                .contains("integration.error")
                .contains("integration.provider.unavailable");
    }

    @Test
    void should_localizeIntegrationErrorsByLocaleAndReason() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.integration.error", Locale.ENGLISH, "An external integration error occurred.");
        source.addMessage(
                MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE,
                Locale.ENGLISH,
                "The external provider is temporarily unavailable.");
        source.addMessage(
                MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE,
                Locale.forLanguageTag("ar"),
                "مزود الخدمة الخارجي غير متاح مؤقتاً.");
        IntegrationErrorLocalizer localizer = new IntegrationErrorLocalizer(new MessageService(source));

        assertThat(localizer
                        .toApiError(IntegrationException.providerUnavailable(), Locale.forLanguageTag("ar"))
                        .code())
                .isEqualTo(ErrorCodes.INTEGRATION_ERROR);
        assertThat(localizer.messageForReason(
                        IntegrationException.IntegrationFailureReason.PROVIDER_UNAVAILABLE,
                        Locale.forLanguageTag("ar")))
                .isEqualTo("مزود الخدمة الخارجي غير متاح مؤقتاً.");
    }
}
