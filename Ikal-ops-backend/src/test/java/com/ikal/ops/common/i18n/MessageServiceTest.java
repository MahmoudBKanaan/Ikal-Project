package com.ikal.ops.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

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

        String message = service.getMessage("field.required", new Object[]{"nameEn"}, Locale.ENGLISH);

        assertThat(message).isEqualTo("Field nameEn is required.");
    }

    @Test
    void defaultsNullLocaleToEnglish() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.access.denied", null)).isEqualTo("Access denied.");
    }

    @Test
    void missingMessageCodeFallsBackToCode() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("unknown.message.code", Locale.ENGLISH)).isEqualTo("unknown.message.code");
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
        messageSource.addMessage("error.validation.failed", Locale.forLanguageTag("ar"), "Arabic validation failed.");
        messageSource.addMessage("error.access.denied", Locale.ENGLISH, "Access denied.");
        messageSource.addMessage("field.required", Locale.ENGLISH, "Field {0} is required.");
        return messageSource;
    }
}
