package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.RateLimitErrorLocalizer;
import com.ikal.ops.common.exception.RateLimitException;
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
 * Guards SKB rule: Add localized rate-limit error responses.
 *
 * <p>SKB §9.2 / §15.4 — rate-limit errors use request locale via MessageService.
 */
@Tag("unit")
class LocalizedRateLimitErrorResponsesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "RateLimitErrorLocalizer.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "RateLimitException.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentLocalizedRateLimitErrorResponses() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Add localized rate-limit error responses")
                .contains("RateLimitException")
                .contains("RateLimitErrorLocalizer")
                .contains("HttpStatus.TOO_MANY_REQUESTS");

        assertThat(localizer)
                .contains("Add localized rate-limit error responses")
                .contains("rateLimitExceededMessage")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(exception)
                .contains("login")
                .contains("otp")
                .contains("forMessageKey")
                .contains("generic")
                .contains("RateLimitCategory");

        assertThat(standards)
                .contains("### Localized rate-limit error responses (mandatory)")
                .contains("**Add localized rate-limit error responses.**")
                .contains("rate_limit.exceeded")
                .contains("rate_limit.otp");
    }

    @Test
    void should_localizeRateLimitErrorsByLocaleAndCategory() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.rate_limit.exceeded", Locale.ENGLISH, "Rate limit exceeded. Please try again later.");
        source.addMessage(
                MessageCatalog.RATE_LIMIT_OTP,
                Locale.ENGLISH,
                "Too many verification code requests. Please try again later.");
        source.addMessage(
                MessageCatalog.RATE_LIMIT_OTP,
                Locale.forLanguageTag("ar"),
                "طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
        RateLimitErrorLocalizer localizer = new RateLimitErrorLocalizer(new MessageService(source));

        assertThat(localizer.toApiError(RateLimitException.otp(), Locale.forLanguageTag("ar")).code())
                .isEqualTo(ErrorCodes.RATE_LIMIT_EXCEEDED);
        assertThat(localizer.messageForCategory(
                        RateLimitException.RateLimitCategory.OTP, Locale.forLanguageTag("ar")))
                .isEqualTo("طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
    }
}
