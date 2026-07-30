package com.ikal.ops.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ClassPathResource;

/**
 * Unit tests for expanded Arabic and English message bundles (SKB §8.1, §15.6).
 *
 * <p><strong>Expand Arabic and English message bundles.</strong>
 */
@Tag("unit")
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
        assertThat(service.getMessage(MessageCatalog.SECURITY_LOGIN_FAILED, Locale.forLanguageTag("ar")))
                .contains("كلمة المرور");
        assertThat(service.getMessage(MessageCatalog.UPLOAD_FILE_TOO_LARGE, Locale.forLanguageTag("ar")))
                .isNotEqualTo(MessageCatalog.UPLOAD_FILE_TOO_LARGE);
    }

    @Test
    void resolvesEnglishMessagesFromApplicationBundle() {
        MessageService service = new MessageService(messageSource());

        assertThat(service.getMessage("error.access.denied", Locale.ENGLISH)).isEqualTo("Access denied.");
        assertThat(service.getMessage("error.validation.failed", Locale.ENGLISH)).isEqualTo("Validation failed.");
        assertThat(service.getMessage("error.internal", Locale.ENGLISH)).isEqualTo("Unexpected server error.");
        assertThat(service.getMessage("order.not_found_or_access_denied", Locale.ENGLISH))
                .isEqualTo("Order was not found or you do not have access.");
        assertThat(service.getMessage(MessageCatalog.SECURITY_OTP_INVALID, Locale.ENGLISH))
                .isEqualTo("Invalid verification code.");
        assertThat(service.getMessage(MessageCatalog.RATE_LIMIT_LOGIN, Locale.ENGLISH))
                .contains("login");
    }

    @Test
    void englishAndArabicBundlesExposeTheSameMessageCodes() throws IOException {
        Set<String> englishKeys = loadKeys(MessageCatalog.BUNDLE_EN_RESOURCE);
        Set<String> arabicKeys = loadKeys(MessageCatalog.BUNDLE_AR_RESOURCE);

        assertThat(englishKeys).containsExactlyInAnyOrderElementsOf(arabicKeys);
    }

    @Test
    void expandedBundlesContainRequiredCatalogKeysAndPrefixes() throws IOException {
        Set<String> englishKeys = loadKeys(MessageCatalog.BUNDLE_EN_RESOURCE);
        Set<String> arabicKeys = loadKeys(MessageCatalog.BUNDLE_AR_RESOURCE);

        assertThat(englishKeys).hasSizeGreaterThanOrEqualTo(MessageCatalog.MIN_EXPANDED_KEY_COUNT);
        assertThat(arabicKeys).hasSizeGreaterThanOrEqualTo(MessageCatalog.MIN_EXPANDED_KEY_COUNT);

        assertThat(englishKeys).containsAll(MessageCatalog.requiredKeys());
        assertThat(arabicKeys).containsAll(MessageCatalog.requiredKeys());

        for (String prefix : MessageCatalog.requiredPrefixes()) {
            assertThat(englishKeys.stream().anyMatch(k -> k.startsWith(prefix)))
                    .as("english keys should include prefix %s", prefix)
                    .isTrue();
            assertThat(arabicKeys.stream().anyMatch(k -> k.startsWith(prefix)))
                    .as("arabic keys should include prefix %s", prefix)
                    .isTrue();
        }
    }

    @Test
    void everyErrorCodeMessageKeyResolvesInBothLocales() {
        MessageService service = new MessageService(messageSource());

        for (String code : ErrorCodes.standardCodes()) {
            String key = ErrorCodes.messageKey(code);
            assertThat(service.getMessage(key, Locale.ENGLISH))
                    .as("EN message for %s", key)
                    .isNotEqualTo(key);
            assertThat(service.getMessage(key, Locale.forLanguageTag("ar")))
                    .as("AR message for %s", key)
                    .isNotEqualTo(key);
        }
    }

    @Test
    void expandedSecurityAndUploadMessagesDoNotEmbedSecrets() throws IOException {
        Properties english = loadProperties(MessageCatalog.BUNDLE_EN_RESOURCE);
        Properties arabic = loadProperties(MessageCatalog.BUNDLE_AR_RESOURCE);

        for (String key : MessageCatalog.requiredKeys()) {
            if (!key.startsWith("security.") && !key.startsWith("upload.")) {
                continue;
            }
            String en = english.getProperty(key, "");
            String ar = arabic.getProperty(key, "");
            assertThat(en.toLowerCase(Locale.ROOT)).doesNotContain("password123");
            assertThat(en.toLowerCase(Locale.ROOT)).doesNotContain("otp=");
            assertThat(en.toLowerCase(Locale.ROOT)).doesNotContain("bearer ");
            assertThat(ar).doesNotContain("password123");
        }
    }

    @Test
    void beanValidationBundlesHaveArabicAndEnglishParityForExpandedConstraints() throws IOException {
        Set<String> en = loadKeys("ValidationMessages.properties");
        Set<String> ar = loadKeys("ValidationMessages_ar.properties");

        assertThat(en).containsExactlyInAnyOrderElementsOf(ar);
        assertThat(en)
                .contains(
                        "jakarta.validation.constraints.NotBlank.message",
                        "jakarta.validation.constraints.Email.message",
                        "jakarta.validation.constraints.Size.message",
                        "validation.no_control_characters",
                        "validation.arabic_safe_text",
                        "validation.code_point_length");
    }

    private ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename(MessageCatalog.SPRING_BASENAME);
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }

    private Set<String> loadKeys(String path) throws IOException {
        return loadProperties(path).stringPropertyNames();
    }

    private Properties loadProperties(String path) throws IOException {
        Properties properties = new Properties();
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }
}
