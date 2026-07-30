package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.i18n.MessageCatalog;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/**
 * Guards SKB rule: Expand Arabic and English message bundles.
 *
 * <p>SKB §8.1 / §15.6 — bilingual AR/EN catalogs with key parity.
 */
@Tag("unit")
class ExpandedMessageBundlesTest {

    private static final Path MESSAGES_EN =
            Path.of("src", "main", "resources", "i18n", "messages_en.properties");
    private static final Path MESSAGES_AR =
            Path.of("src", "main", "resources", "i18n", "messages_ar.properties");
    private static final Path VALIDATION_EN = Path.of("src", "main", "resources", "ValidationMessages.properties");
    private static final Path VALIDATION_AR =
            Path.of("src", "main", "resources", "ValidationMessages_ar.properties");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path CATALOG = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "i18n", "MessageCatalog.java");

    @Test
    void should_documentExpandedMessageBundles() throws IOException {
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String catalog = Files.readString(CATALOG, StandardCharsets.UTF_8);
        String en = Files.readString(MESSAGES_EN, StandardCharsets.UTF_8);
        String ar = Files.readString(MESSAGES_AR, StandardCharsets.UTF_8);

        assertThat(standards)
                .contains("### Expanded Arabic and English message bundles (mandatory)")
                .contains("**Expand Arabic and English message bundles.**")
                .contains("messages_en.properties")
                .contains("messages_ar.properties")
                .contains("MessageCatalog.requiredKeys()");

        assertThat(catalog)
                .contains("Expand Arabic and English message bundles")
                .contains("requiredKeys")
                .contains("MIN_EXPANDED_KEY_COUNT");

        assertThat(en).contains("Expand Arabic and English message bundles");
        assertThat(ar).contains("Expand Arabic and English message bundles");
        assertThat(en).contains("security.login.failed=");
        assertThat(ar).contains("security.login.failed=");
        assertThat(en).contains("rate_limit.otp=");
        assertThat(ar).contains("rate_limit.otp=");
    }

    @Test
    void should_keepApplicationBundleParityAndRequiredKeys() throws IOException {
        Set<String> en = loadKeys(MessageCatalog.BUNDLE_EN_RESOURCE);
        Set<String> ar = loadKeys(MessageCatalog.BUNDLE_AR_RESOURCE);

        assertThat(en).containsExactlyInAnyOrderElementsOf(ar);
        assertThat(en).containsAll(MessageCatalog.requiredKeys());
        assertThat(en.size()).isGreaterThanOrEqualTo(MessageCatalog.MIN_EXPANDED_KEY_COUNT);
    }

    @Test
    void should_expandBeanValidationBundlesWithParity() throws IOException {
        assertThat(Files.exists(VALIDATION_EN)).isTrue();
        assertThat(Files.exists(VALIDATION_AR)).isTrue();

        Set<String> en = loadKeys("ValidationMessages.properties");
        Set<String> ar = loadKeys("ValidationMessages_ar.properties");
        assertThat(en).containsExactlyInAnyOrderElementsOf(ar);
        assertThat(en).contains("jakarta.validation.constraints.NotBlank.message");
    }

    private Set<String> loadKeys(String classpath) throws IOException {
        Properties properties = new Properties();
        ClassPathResource resource = new ClassPathResource(classpath);
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties.stringPropertyNames();
    }
}
