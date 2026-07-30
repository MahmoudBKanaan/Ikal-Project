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
 * Guards SKB rule: Ensure production never returns stack traces.
 *
 * <p>SKB §15.4 — production (and safe defaults) must never include stack traces in HTTP error
 * responses.
 */
@Tag("unit")
class ProductionNeverReturnsStackTracesTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path API_ERROR =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ApiError.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path PRODUCTION_YML = Path.of("src", "main", "resources", "application-production.yml");
    private static final Path BASE_YML = Path.of("src", "main", "resources", "application.yml");

    @Test
    void should_documentProductionNeverReturnsStackTraces() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String apiError = Files.readString(API_ERROR, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String production = Files.readString(PRODUCTION_YML, StandardCharsets.UTF_8);
        String base = Files.readString(BASE_YML, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Ensure production never returns stack traces")
                .contains("log.error")
                .doesNotContain("printStackTrace")
                .doesNotContain("getStackTrace()");

        assertThat(apiError)
                .contains("Ensure production never returns stack traces")
                .doesNotContain("stackTrace")
                .doesNotContain("StackTrace");

        assertThat(standards)
                .contains("### Production never returns stack traces (mandatory)")
                .contains("**Ensure production never returns stack traces.**")
                .contains("include-stacktrace: never");

        assertThat(production)
                .contains("include-stacktrace: never")
                .contains("include-exception: false");

        assertThat(base)
                .contains("include-stacktrace: never")
                .contains("include-exception: false");
    }

    @Test
    void should_configureProductionAndBaseYamlToNeverIncludeStacktraces() {
        Properties production = loadYaml("application-production.yml");
        Properties base = loadYaml("application.yml");
        Properties staging = loadYaml("application-staging.yml");

        assertThat(production)
                .containsEntry("server.error.include-stacktrace", "never")
                .containsEntry("server.error.include-exception", false)
                .containsEntry("server.error.include-message", "never")
                .containsEntry("server.error.include-binding-errors", "never");

        assertThat(base)
                .containsEntry("server.error.include-stacktrace", "never")
                .containsEntry("server.error.include-exception", false);

        assertThat(staging)
                .containsEntry("server.error.include-stacktrace", "never")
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
