package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

/**
 * Guards SKB rule: Ensure production never returns internal secret references.
 *
 * <p>SKB §15.2 — production (and safe defaults) must never include secret-manager ARNs, KMS ARNs,
 * passwords, API keys, private-key material, credentialed connection strings, or similar internal
 * secret references in HTTP error responses.
 */
@Tag("unit")
class ProductionNeverReturnsInternalSecretReferencesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path API_ERROR =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiError.java");
    private static final Path ERROR_CODES =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ErrorCodes.java");
    private static final Path INTEGRATION_EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "IntegrationException.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path PRODUCTION_YML = Path.of("src", "main", "resources", "application-production.yml");
    private static final Path BASE_YML = Path.of("src", "main", "resources", "application.yml");
    private static final Path MESSAGES_EN = Path.of("src", "main", "resources", "i18n", "messages_en.properties");
    private static final Path MESSAGES_AR = Path.of("src", "main", "resources", "i18n", "messages_ar.properties");

    @Test
    void should_documentProductionNeverReturnsInternalSecretReferences() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String apiError = Files.readString(API_ERROR, StandardCharsets.UTF_8);
        String errorCodes = Files.readString(ERROR_CODES, StandardCharsets.UTF_8);
        String integration = Files.readString(INTEGRATION_EXCEPTION, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String production = Files.readString(PRODUCTION_YML, StandardCharsets.UTF_8);
        String base = Files.readString(BASE_YML, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Ensure production never returns internal secret references")
                .contains("safeInternalError")
                .contains("catalogApiError")
                .contains("ErrorCodes.INTERNAL_ERROR")
                // Client path must not feed exception text (often contains secret refs) into ApiError.
                .doesNotContain("exception.getMessage()")
                .doesNotContain("exception.getLocalizedMessage()");

        assertThat(apiError)
                .contains("Ensure production never returns internal secret references")
                .contains("secret-manager ARNs");

        assertThat(errorCodes).contains("Ensure production never returns internal secret references");

        assertThat(integration)
                .contains("secret-manager/KMS references")
                .contains("catalog keys only");

        assertThat(standards)
                .contains("### Production never returns internal secret references (mandatory)")
                .contains("**Ensure production never returns internal secret references.**")
                .contains("arn:aws:secretsmanager")
                .contains("include-message: never");

        assertThat(production)
                .contains("include-message: never")
                .contains("Ensure production never returns internal secret references");

        assertThat(base)
                .contains("include-message: never")
                .contains("never expose internal secret references");
    }

    @Test
    void should_keepMessageCatalogsFreeOfSecretMaterial() throws IOException {
        String en = Files.readString(MESSAGES_EN, StandardCharsets.UTF_8);
        String ar = Files.readString(MESSAGES_AR, StandardCharsets.UTF_8);

        assertThat(en)
                .contains("never include secrets, OTP values, or tokens")
                .doesNotContain("arn:aws:secretsmanager")
                .doesNotContain("arn:aws:kms")
                .doesNotContain("AKIA")
                .doesNotContain("BEGIN PRIVATE KEY")
                .doesNotContain("BEGIN RSA PRIVATE KEY")
                .doesNotContain("sk_live_")
                .doesNotMatch("(?m)^\\s*password\\s*=")
                .doesNotContain("/run/secrets/")
                .doesNotContain("secrets/production/");

        assertThat(ar)
                .doesNotContain("arn:aws:secretsmanager")
                .doesNotContain("AKIA")
                .doesNotContain("BEGIN PRIVATE KEY")
                .doesNotContain("sk_live_")
                .doesNotMatch("(?m)^\\s*password\\s*=");
    }

    @Test
    void should_configureProductionAndBaseYamlToNeverIncludeExceptionMessages() {
        Properties production = loadYaml("application-production.yml");
        Properties base = loadYaml("application.yml");
        Properties staging = loadYaml("application-staging.yml");

        assertThat(production)
                .containsEntry("server.error.include-message", "never")
                .containsEntry("server.error.include-exception", false);

        assertThat(base)
                .containsEntry("server.error.include-message", "never")
                .containsEntry("server.error.include-exception", false);

        assertThat(staging)
                .containsEntry("server.error.include-message", "never")
                .containsEntry("server.error.include-exception", false);
    }

    private static Properties loadYaml(String resourceName) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource(resourceName));
        Properties properties = factory.getObject();
        assertThat(properties).isNotNull();
        return properties;
    }
}
