package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

class ApplicationYamlTest {

    @Test
    void applicationYamlContainsKnowledgeBaseFoundationConfiguration() {
        Properties properties = loadApplicationYaml();

        assertThat(properties)
                .containsEntry("spring.application.name", "ikal-ops-backend")
                .containsEntry("spring.flyway.enabled", true)
                .containsEntry("spring.flyway.locations", "classpath:db/migration")
                .containsEntry("spring.jpa.hibernate.ddl-auto", "validate")
                .containsEntry("spring.jpa.open-in-view", false)
                .containsEntry("spring.jackson.deserialization.fail-on-unknown-properties", true)
                .containsEntry("spring.messages.basename", "i18n/messages")
                .containsEntry("logging.pattern.level", "%5p [requestId:%X{requestId:-none}]")
                .containsEntry("management.endpoints.web.exposure.include", "health,info,metrics,prometheus")
                .containsEntry("management.endpoint.health.probes.enabled", true)
                .containsEntry("management.endpoint.health.show-details", "when_authorized")
                .containsEntry("server.port", 8080)
                .containsEntry("server.compression.enabled", true)
                .containsEntry("server.compression.min-response-size", "1KB")
                .containsEntry("server.compression.mime-types",
                        "application/json,application/problem+json,application/xml,text/html,text/xml,text/plain,text/css,text/javascript,application/javascript")
                .containsEntry("springdoc.api-docs.path", "/api-docs")
                .containsEntry("springdoc.swagger-ui.path", "/swagger-ui.html")
                .containsEntry("ikal.api.base-path", "/api/v1");
    }

    @Test
    void applicationYamlUsesPostgresAndJwtPlaceholdersWithoutRealSecrets() {
        Properties properties = loadApplicationYaml();

        assertThat(properties.getProperty("spring.datasource.url")).startsWith("jdbc:postgresql://");
        assertThat(properties.getProperty("spring.datasource.password")).contains("DB_PASSWORD");
        assertThat(properties.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri"))
                .contains("OIDC_ISSUER_URI");
        assertThat(properties.getProperty("ikal.api.audience")).contains("OIDC_AUDIENCE");
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "dev", "staging", "production"})
    void profileSpecificMainYamlFilesContainKnowledgeBaseFoundationConfiguration(String profile) {
        Properties properties = loadApplicationYaml("application-" + profile + ".yml");

        assertThat(properties)
                .containsEntry("spring.config.activate.on-profile", profile)
                .containsEntry("spring.flyway.enabled", true)
                .containsEntry("spring.flyway.locations", "classpath:db/migration")
                .containsEntry("spring.jpa.hibernate.ddl-auto", "validate")
                .containsEntry("spring.jpa.open-in-view", false)
                .containsEntry("spring.jpa.properties.hibernate.jdbc.time_zone", "UTC")
                .containsEntry("management.endpoints.web.exposure.include", "health,info,metrics,prometheus")
                .containsEntry("management.endpoint.health.probes.enabled", true)
                .containsEntry("management.endpoint.health.show-details", "when_authorized")
                .containsEntry("server.port", "${SERVER_PORT:8080}")
                .containsEntry("springdoc.api-docs.path", "/api-docs")
                .containsEntry("springdoc.swagger-ui.path", "/swagger-ui.html")
                .containsEntry("ikal.api.base-path", "/api/v1");

        assertThat(properties.getProperty("spring.datasource.url")).contains("postgresql");
        assertThat(properties.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri"))
                .contains("OIDC_ISSUER_URI");
        assertThat(properties.getProperty("ikal.redis.host")).contains("REDIS_HOST");
        assertThat(properties.getProperty("ikal.redis.port")).contains("REDIS_PORT");
    }

    @Test
    void profileSpecificYamlFilesDefineExpectedEnvironmentControls() {
        Map<String, Set<String>> requiredControlsByProfile = Map.of(
                "application-dev.yml", Set.of("ikal.environment.fake-data-only", "ikal.environment.resettable"),
                "application-staging.yml", Set.of(
                        "ikal.environment.production-like",
                        "ikal.environment.smoke-tests-required",
                        "ikal.environment.security-tests-required",
                        "ikal.environment.manual-validation-required"),
                "application-production.yml", Set.of(
                        "ikal.environment.real-operations",
                        "ikal.environment.manual-deployment-approval-required",
                        "ikal.environment.backups-required",
                        "ikal.environment.audit-logging-required",
                        "ikal.environment.monitoring-required",
                        "ikal.environment.direct-db-edits-forbidden"));

        requiredControlsByProfile.forEach((fileName, controls) -> {
            Properties properties = loadApplicationYaml(fileName);
            assertThat(controls).allSatisfy(control -> assertThat(properties).containsEntry(control, true));
        });
    }

    @Test
    void devProfileAdvertisesTheDockerKeycloakBrowserPortInsteadOfTheExpoPort() {
        Properties properties = loadApplicationYaml("application-dev.yml");

        assertThat(properties.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri"))
                .isEqualTo("${OIDC_ISSUER_URI:http://localhost:18080/realms/ikal-dev}");
        assertThat(properties.getProperty("spring.security.oauth2.resourceserver.jwt.jwk-set-uri"))
                .isEqualTo(
                        "${OIDC_JWK_SET_URI:http://localhost:18080/realms/ikal-dev/protocol/openid-connect/certs}");
    }

    @Test
    void testProfileYamlSupportsCiAndTestcontainers() {
        Properties properties = loadApplicationYaml("application-test.yml");

        assertThat(properties)
                .containsEntry("spring.flyway.enabled", true)
                .containsEntry("spring.flyway.locations", "classpath:db/migration")
                .containsEntry("spring.jpa.hibernate.ddl-auto", "validate")
                .containsEntry("spring.jpa.open-in-view", false)
                .containsEntry("spring.jpa.properties.hibernate.jdbc.time_zone", "UTC")
                .containsEntry("management.endpoints.web.exposure.include", "health,info,metrics,prometheus")
                .containsEntry("management.endpoint.health.probes.enabled", true)
                .containsEntry("management.endpoint.health.show-details", "always")
                .containsEntry("ikal.api.base-path", "/api/v1");
        assertThat(properties.getProperty("spring.datasource.url")).contains("TEST_DB_URL");
        assertThat(properties.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri"))
                .contains("TEST_OIDC_ISSUER_URI");
        assertThat(properties.getProperty("ikal.api.audience")).contains("TEST_OIDC_AUDIENCE");
    }

    private static Properties loadApplicationYaml() {
        return loadApplicationYaml("application.yml");
    }

    private static Properties loadApplicationYaml(String resourceName) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource(resourceName));
        Properties properties = factory.getObject();
        assertThat(properties).isNotNull();
        return properties;
    }
}
