package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.AccessDeniedErrorLocalizer;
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
 * Guards SKB rule: Add localized access denied responses.
 *
 * <p>SKB §15.4 — access denied errors use request locale via MessageService.
 */
@Tag("unit")
class LocalizedAccessDeniedResponsesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "AccessDeniedErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentLocalizedAccessDeniedResponses() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Add localized access denied responses")
                .contains("AccessDeniedErrorLocalizer")
                .contains("AccessDeniedException");

        assertThat(localizer)
                .contains("Add localized access denied responses")
                .contains("accessDeniedMessage")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### Localized access denied responses (mandatory)")
                .contains("**Add localized access denied responses.**")
                .contains("security.access_denied");
    }

    @Test
    void should_localizeAccessDeniedByLocale() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.access.denied", Locale.ENGLISH, "Access denied.");
        source.addMessage("error.access.denied", Locale.forLanguageTag("ar"), "تم رفض الوصول.");
        AccessDeniedErrorLocalizer localizer = new AccessDeniedErrorLocalizer(new MessageService(source));

        assertThat(localizer.toApiError(Locale.forLanguageTag("ar")).code())
                .isEqualTo(ErrorCodes.SECURITY_ACCESS_DENIED);
        assertThat(localizer.accessDeniedMessage(Locale.forLanguageTag("ar"))).isEqualTo("تم رفض الوصول.");
    }
}
