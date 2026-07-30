package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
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
 * Guards SKB rule: Add localized not-found-or-access-denied responses.
 *
 * <p>SKB §9.3 / §15.4 — anti-enumeration not-found-or-access-denied with locale-aware messages.
 */
@Tag("unit")
class LocalizedNotFoundOrAccessDeniedResponsesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path LOCALIZER = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "exception",
            "NotFoundOrAccessDeniedErrorLocalizer.java");
    private static final Path EXCEPTION = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "exception",
            "NotFoundOrAccessDeniedException.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentLocalizedNotFoundOrAccessDeniedResponses() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Add localized not-found-or-access-denied responses")
                .contains("NotFoundOrAccessDeniedException")
                .contains("NotFoundOrAccessDeniedErrorLocalizer")
                .contains("HttpStatus.NOT_FOUND");

        assertThat(localizer)
                .contains("Add localized not-found-or-access-denied responses")
                .contains("messageKeyForResource")
                .contains("toApiError");

        assertThat(exception)
                .contains("forResource")
                .contains("forMessageKey")
                .contains("generic");

        assertThat(standards)
                .contains("### Localized not-found-or-access-denied responses (mandatory)")
                .contains("**Add localized not-found-or-access-denied responses.**")
                .contains("resource.not_found_or_access_denied");
    }

    @Test
    void should_localizeResourceScopedMessage() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(
                "error.not_found_or_access_denied",
                Locale.ENGLISH,
                "The resource was not found or you do not have access.");
        source.addMessage(
                "order.not_found_or_access_denied",
                Locale.ENGLISH,
                "Order was not found or you do not have access.");
        NotFoundOrAccessDeniedErrorLocalizer localizer =
                new NotFoundOrAccessDeniedErrorLocalizer(new MessageService(source));

        assertThat(localizer
                        .toApiError(NotFoundOrAccessDeniedException.forResource("order"), Locale.ENGLISH)
                        .code())
                .isEqualTo(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED);
        assertThat(localizer.messageForResource("order", Locale.ENGLISH))
                .isEqualTo("Order was not found or you do not have access.");
    }
}
