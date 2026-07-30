package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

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
 * Guards SKB rule: Add fallback-to-English behavior when Arabic message is missing.
 *
 * <p>SKB §15.6 — MessageService falls back to English when Arabic text is absent.
 */
@Tag("unit")
class EnglishMessageFallbackTest {

    private static final Path MESSAGE_SERVICE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "i18n", "MessageService.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path PACKAGE_INFO = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "i18n", "package-info.java");

    @Test
    void should_documentEnglishFallbackWhenArabicMissing() throws IOException {
        String service = Files.readString(MESSAGE_SERVICE, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String packageInfo = Files.readString(PACKAGE_INFO, StandardCharsets.UTF_8);

        assertThat(service)
                .contains("Add fallback-to-English behavior when Arabic message is missing")
                .contains("shouldFallbackToEnglish")
                .contains("NoSuchMessageException")
                .contains("DEFAULT_LOCALE");

        assertThat(standards)
                .contains("### Fallback-to-English when Arabic message is missing (mandatory)")
                .contains("**Add fallback-to-English behavior when Arabic message is missing.**")
                .contains("MessageService");

        assertThat(packageInfo)
                .contains("Add fallback-to-English behavior when Arabic message is missing");
    }

    @Test
    void should_returnEnglishWhenArabicKeyMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("only.english", Locale.ENGLISH, "English text");
        MessageService service = new MessageService(source);

        assertThat(service.getMessage("only.english", Locale.forLanguageTag("ar")))
                .isEqualTo("English text");
        assertThat(MessageService.shouldFallbackToEnglish(Locale.forLanguageTag("ar"))).isTrue();
    }
}
