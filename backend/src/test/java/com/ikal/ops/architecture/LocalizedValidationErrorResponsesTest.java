package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.exception.GlobalExceptionHandler;
import com.ikal.ops.common.exception.ValidationErrorLocalizer;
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
 * Guards SKB rule: Add localized validation error responses.
 *
 * <p>SKB §8.4 / §15.4 — validation errors use request locale via MessageService.
 */
@Tag("unit")
class LocalizedValidationErrorResponsesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "ValidationErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentLocalizedValidationErrorResponses() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Add localized validation error responses")
                .contains("ValidationErrorLocalizer")
                .contains("validationApiError")
                .contains("MethodArgumentNotValidException");

        assertThat(localizer)
                .contains("Add localized validation error responses")
                .contains("validationFailedMessage")
                .contains("localizeFieldError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### Localized validation error responses (mandatory)")
                .contains("**Add localized validation error responses.**")
                .contains("ValidationErrorLocalizer");
    }

    @Test
    void should_localizeValidationFailedMessageByLocale() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.validation.failed", Locale.ENGLISH, "Validation failed.");
        source.addMessage("error.validation.failed", Locale.forLanguageTag("ar"), "فشل التحقق من صحة البيانات.");
        ValidationErrorLocalizer localizer = new ValidationErrorLocalizer(new MessageService(source));

        assertThat(localizer.validationFailedMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("فشل التحقق من صحة البيانات.");
        assertThat(GlobalExceptionHandler.class.getConstructors()).isNotEmpty();
    }
}
