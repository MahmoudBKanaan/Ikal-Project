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
 * Guards SKB rule: Ensure production never returns SQL errors.
 *
 * <p>SKB §15.2 — production (and safe defaults) must never include SQL, JDBC/PSQL messages, or
 * database vendor diagnostics in HTTP error responses.
 */
@Tag("unit")
class ProductionNeverReturnsSqlErrorsTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path API_ERROR =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiError.java");
    private static final Path ERROR_CODES =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ErrorCodes.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path PRODUCTION_YML = Path.of("src", "main", "resources", "application-production.yml");
    private static final Path BASE_YML = Path.of("src", "main", "resources", "application.yml");

    @Test
    void should_documentProductionNeverReturnsSqlErrors() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String apiError = Files.readString(API_ERROR, StandardCharsets.UTF_8);
        String errorCodes = Files.readString(ERROR_CODES, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String production = Files.readString(PRODUCTION_YML, StandardCharsets.UTF_8);
        String base = Files.readString(BASE_YML, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Ensure production never returns SQL errors")
                .contains("DataAccessException")
                .contains("SQLException")
                .contains("PersistenceException")
                .contains("handleDataAccess")
                .contains("safeInternalError")
                .contains("ErrorCodes.INTERNAL_ERROR")
                .contains("log.error")
                // Client path must not feed exception text (often SQL) into ApiError.
                .doesNotContain("exception.getMessage()")
                .doesNotContain("getMostSpecificCause()");

        assertThat(apiError)
                .contains("Ensure production never returns SQL errors")
                .contains("SQL statements");

        assertThat(errorCodes).contains("Ensure production never returns SQL errors");

        assertThat(standards)
                .contains("### Production never returns SQL errors (mandatory)")
                .contains("**Ensure production never returns SQL errors.**")
                .contains("DataAccessException")
                .contains("SQLException")
                .contains("PersistenceException")
                .contains("include-message: never");

        assertThat(production)
                .contains("include-message: never")
                .contains("Ensure production never returns SQL errors");

        assertThat(base)
                .contains("include-message: never")
                .contains("never expose SQL");
    }

    @Test
    void should_configureProductionAndBaseYamlToNeverIncludeExceptionMessages() {
        // include-message: never prevents Spring's default error page from echoing SQL/vendor text.
        Properties production = loadYaml("application-production.yml");
        Properties base = loadYaml("application.yml");
        Properties staging = loadYaml("application-staging.yml");

        assertThat(production)
                .containsEntry("server.error.include-message", "never")
                .containsEntry("server.error.include-exception", false)
                .containsEntry("server.error.include-stacktrace", "never");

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
