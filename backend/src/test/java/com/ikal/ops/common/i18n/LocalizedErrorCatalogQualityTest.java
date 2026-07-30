package com.ikal.ops.common.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class LocalizedErrorCatalogQualityTest {
    private static final Pattern ARABIC_SCRIPT = Pattern.compile("\\p{IsArabic}");
    private static final Set<String> ERROR_PREFIXES = Set.of(
            "error.", "security.", "business.", "upload.", "rate_limit.", "integration.");

    @Test
    void everyClientFacingErrorHasDistinctEnglishAndArabicMessages() throws Exception {
        Properties english = load(MessageCatalog.BUNDLE_EN_RESOURCE);
        Properties arabic = load(MessageCatalog.BUNDLE_AR_RESOURCE);
        Set<String> errorKeys = new TreeSet<>();
        english.stringPropertyNames().stream()
                .filter(LocalizedErrorCatalogQualityTest::isClientFacingError)
                .forEach(errorKeys::add);

        assertThat(errorKeys).isNotEmpty();
        assertThat(arabic.stringPropertyNames()).containsAll(errorKeys);
        for (String key : errorKeys) {
            String messageEn = english.getProperty(key);
            String messageAr = arabic.getProperty(key);
            assertThat(messageEn).as(key + " English").isNotBlank();
            assertThat(messageAr).as(key + " Arabic").isNotBlank().isNotEqualTo(messageEn);
            assertThat(ARABIC_SCRIPT.matcher(messageAr).find())
                    .as(key + " must contain Arabic script")
                    .isTrue();
        }
    }

    @Test
    void everyScopedNotFoundMessageIsLocalizedWithoutRevealingExistence() throws Exception {
        Properties english = load(MessageCatalog.BUNDLE_EN_RESOURCE);
        Properties arabic = load(MessageCatalog.BUNDLE_AR_RESOURCE);
        Set<String> scopedKeys = new TreeSet<>();
        english.stringPropertyNames().stream()
                .filter(key -> key.endsWith(".not_found_or_access_denied"))
                .forEach(scopedKeys::add);

        assertThat(scopedKeys)
                .contains("order.not_found_or_access_denied", "customer.not_found_or_access_denied",
                        "employee.not_found_or_access_denied", "file.not_found_or_access_denied");
        for (String key : scopedKeys) {
            assertThat(arabic.getProperty(key)).isNotBlank();
            assertThat(ARABIC_SCRIPT.matcher(arabic.getProperty(key)).find()).isTrue();
            assertThat(english.getProperty(key).toLowerCase())
                    .contains("not found", "access")
                    .doesNotContain("exists but");
        }
    }

    private static boolean isClientFacingError(String key) {
        return ERROR_PREFIXES.stream().anyMatch(key::startsWith)
                || key.endsWith(".not_found_or_access_denied");
    }

    private static Properties load(String resource) throws Exception {
        Properties properties = new Properties();
        try (var stream = LocalizedErrorCatalogQualityTest.class.getClassLoader()
                .getResourceAsStream(resource)) {
            assertThat(stream).as(resource).isNotNull();
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        return properties;
    }
}
