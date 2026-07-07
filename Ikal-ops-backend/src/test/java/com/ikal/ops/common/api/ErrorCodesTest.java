package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ClassPathResource;

class ErrorCodesTest {

    private static final Pattern ERROR_CODE_PATTERN = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");

    @Test
    void exposesKnowledgeBaseStandardErrorCodes() {
        assertThat(ErrorCodes.standardCodes())
                .containsExactlyInAnyOrder(
                        ErrorCodes.VALIDATION_FAILED,
                        ErrorCodes.REQUEST_INVALID,
                        ErrorCodes.SECURITY_ACCESS_DENIED,
                        ErrorCodes.INTERNAL_ERROR,
                        ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED);
    }

    @Test
    void standardErrorCodesUseStableDotSeparatedApiFormat() {
        assertThat(ErrorCodes.standardCodes())
                .allSatisfy(code -> assertThat(code).matches(ERROR_CODE_PATTERN));
    }

    @Test
    void standardErrorCodesMapToMessageBundleKeys() {
        assertThat(ErrorCodes.messageKey(ErrorCodes.VALIDATION_FAILED)).isEqualTo("error.validation.failed");
        assertThat(ErrorCodes.messageKey(ErrorCodes.REQUEST_INVALID)).isEqualTo("error.request.invalid");
        assertThat(ErrorCodes.messageKey(ErrorCodes.SECURITY_ACCESS_DENIED)).isEqualTo("error.access.denied");
        assertThat(ErrorCodes.messageKey(ErrorCodes.INTERNAL_ERROR)).isEqualTo("error.internal");
        assertThat(ErrorCodes.messageKey(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED)).isEqualTo("error.not_found_or_access_denied");
    }

    @Test
    void unknownErrorCodeMapsToItself() {
        assertThat(ErrorCodes.messageKey("custom.module_error")).isEqualTo("custom.module_error");
    }

    @Test
    void everyStandardErrorCodeHasEnglishAndArabicBundleMessages() {
        MessageServiceProbe messageService = new MessageServiceProbe();

        assertThat(ErrorCodes.standardCodes())
                .allSatisfy(code -> {
                    String messageKey = ErrorCodes.messageKey(code);
                    assertThat(messageService.getMessage(messageKey, Locale.ENGLISH)).isNotEqualTo(messageKey);
                    assertThat(messageService.getMessage(messageKey, Locale.forLanguageTag("ar"))).isNotEqualTo(messageKey);
                });
    }

    @Test
    void bundleFilesContainAllStandardMessageKeys() throws IOException {
        Properties english = loadProperties("i18n/messages_en.properties");
        Properties arabic = loadProperties("i18n/messages_ar.properties");

        assertThat(ErrorCodes.standardCodes())
                .map(ErrorCodes::messageKey)
                .allSatisfy(messageKey -> {
                    assertThat(english).containsKey(messageKey);
                    assertThat(arabic).containsKey(messageKey);
                });
    }

    private Properties loadProperties(String path) throws IOException {
        Properties properties = new Properties();
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private static final class MessageServiceProbe {
        private final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();

        private MessageServiceProbe() {
            messageSource.setBasename("i18n/messages");
            messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
            messageSource.setUseCodeAsDefaultMessage(true);
        }

        private String getMessage(String code, Locale locale) {
            return messageSource.getMessage(code, null, code, locale);
        }
    }
}
