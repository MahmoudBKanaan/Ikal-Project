package com.ikal.ops.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.context.support.ResourceBundleMessageSource;

class MessageBundleTest {

    @Test
    void resolvesArabicMessagesFromApplicationBundle() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.access.denied", Locale.forLanguageTag("ar")))
                .isEqualTo("تم رفض الوصول.");
        assertThat(service.getMessage("error.validation.failed", Locale.forLanguageTag("ar")))
                .isEqualTo("فشل التحقق من صحة البيانات.");
        assertThat(service.getMessage("error.internal", Locale.forLanguageTag("ar")))
                .isEqualTo("حدث خطأ غير متوقع في الخادم.");
        assertThat(service.getMessage("order.not_found_or_access_denied", Locale.forLanguageTag("ar")))
                .isEqualTo("لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.");
    }

    @Test
    void resolvesEnglishMessagesFromApplicationBundle() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.access.denied", Locale.ENGLISH)).isEqualTo("Access denied.");
        assertThat(service.getMessage("error.validation.failed", Locale.ENGLISH)).isEqualTo("Validation failed.");
        assertThat(service.getMessage("error.internal", Locale.ENGLISH)).isEqualTo("Unexpected server error.");
        assertThat(service.getMessage("order.not_found_or_access_denied", Locale.ENGLISH))
                .isEqualTo("Order was not found or you do not have access.");
    }

    @Test
    void englishAndArabicBundlesExposeTheSameMessageCodes() throws IOException {
        Set<String> englishKeys = loadKeys("i18n/messages_en.properties");
        Set<String> arabicKeys = loadKeys("i18n/messages_ar.properties");

        assertThat(englishKeys).containsExactlyInAnyOrderElementsOf(arabicKeys);
    }

    private ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("i18n/messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }

    private Set<String> loadKeys(String path) throws IOException {
        Properties properties = new Properties();
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties.stringPropertyNames();
    }
}
