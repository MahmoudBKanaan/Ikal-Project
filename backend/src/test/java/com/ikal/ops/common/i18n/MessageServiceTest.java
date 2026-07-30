package com.ikal.ops.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for {@link MessageService}, including English fallback (SKB §15.6).
 *
 * <p><strong>Add fallback-to-English behavior when Arabic message is missing.</strong>
 */
@Tag("unit")
class MessageServiceTest {

    @Test
    void resolvesMessageForRequestedLocale() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.validation.failed", Locale.ENGLISH))
                .isEqualTo("Validation failed.");
        assertThat(service.getMessage("error.validation.failed", Locale.forLanguageTag("ar")))
                .isEqualTo("Arabic validation failed.");
    }

    @Test
    void resolvesParameterizedMessage() {
        MessageService service = new MessageService(messageSource());

        String message = service.getMessage("field.required", new Object[] {"nameEn"}, Locale.ENGLISH);

        assertThat(message).isEqualTo("Field nameEn is required.");
    }

    @Test
    void defaultsNullLocaleToEnglish() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.access.denied", (Locale) null)).isEqualTo("Access denied.");
    }

    @Test
    void missingMessageCodeFallsBackToCode() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("unknown.message.code", Locale.ENGLISH)).isEqualTo("unknown.message.code");
        assertThat(service.getMessage("unknown.message.code", Locale.forLanguageTag("ar")))
                .isEqualTo("unknown.message.code");
    }

    @Test
    void fallsBackToEnglishWhenArabicMessageIsMissing() {
        MessageService service = new MessageService(messageSource());

        // English only key — Arabic request must receive English text (SKB §15.6).
        assertThat(service.getMessage("error.access.denied", Locale.forLanguageTag("ar")))
                .isEqualTo("Access denied.");
        assertThat(service.getMessage("error.access.denied", Locale.forLanguageTag("ar-SA")))
                .isEqualTo("Access denied.");
        assertThat(service.getMessage("security.login.failed", "ar")).isEqualTo("Invalid email or password.");
    }

    @Test
    void fallsBackToEnglishWhenArabicMessageIsMissing_withArgs() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("field.required", new Object[] {"nameAr"}, Locale.forLanguageTag("ar")))
                .isEqualTo("Field nameAr is required.");
    }

    @Test
    void doesNotOverrideExistingArabicMessageWithEnglish() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.validation.failed", Locale.forLanguageTag("ar")))
                .isEqualTo("Arabic validation failed.")
                .isNotEqualTo("Validation failed.");
    }

    @Test
    void englishLocaleDoesNotFallBackToOtherLanguages() {
        MessageService service = new MessageService(messageSource());

        // Only Arabic is registered for this key — English request returns the code, not Arabic.
        assertThat(service.getMessage("arabic.only.key", Locale.ENGLISH)).isEqualTo("arabic.only.key");
        assertThat(service.getMessage("arabic.only.key", Locale.forLanguageTag("ar")))
                .isEqualTo("Arabic only text.");
    }

    @Test
    void shouldFallbackToEnglishHelpers() {
        assertThat(MessageService.shouldFallbackToEnglish(Locale.forLanguageTag("ar"))).isTrue();
        assertThat(MessageService.shouldFallbackToEnglish(Locale.forLanguageTag("ar-SA"))).isTrue();
        assertThat(MessageService.shouldFallbackToEnglish(Locale.FRENCH)).isTrue();
        assertThat(MessageService.shouldFallbackToEnglish(Locale.ENGLISH)).isFalse();
        assertThat(MessageService.shouldFallbackToEnglish(Locale.US)).isFalse();
        assertThat(MessageService.shouldFallbackToEnglish(null)).isFalse();

        assertThat(MessageService.isArabicLocale(Locale.forLanguageTag("ar"))).isTrue();
        assertThat(MessageService.isEnglishLocale(Locale.ENGLISH)).isTrue();
    }

    @Test
    void constructorRequiresMessageSource() {
        assertThatThrownBy(() -> new MessageService(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("messageSource is required");
    }

    @Test
    void getMessageRequiresCode() {
        MessageService service = new MessageService(messageSource());

        assertThatThrownBy(() -> service.getMessage(null, Locale.ENGLISH))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("code is required");
    }

    private StaticMessageSource messageSource() {
        StaticMessageSource messageSource = new StaticMessageSource();
        messageSource.addMessage("error.validation.failed", Locale.ENGLISH, "Validation failed.");
        messageSource.addMessage(
                "error.validation.failed", Locale.forLanguageTag("ar"), "Arabic validation failed.");
        messageSource.addMessage("error.access.denied", Locale.ENGLISH, "Access denied.");
        messageSource.addMessage("security.login.failed", Locale.ENGLISH, "Invalid email or password.");
        messageSource.addMessage("field.required", Locale.ENGLISH, "Field {0} is required.");
        messageSource.addMessage("arabic.only.key", Locale.forLanguageTag("ar"), "Arabic only text.");
        return messageSource;
    }
}
