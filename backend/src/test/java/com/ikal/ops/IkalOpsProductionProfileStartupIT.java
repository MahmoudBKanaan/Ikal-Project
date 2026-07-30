package com.ikal.ops;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

@Tag("integration")
class IkalOpsProductionProfileStartupIT {

    private static final String PLACEHOLDER_DATABASE_URL =
            "jdbc:postgresql://database.invalid:5432/ikal_smoke_test";
    private static final String PLACEHOLDER_ISSUER =
            "https://identity.invalid/realms/ikal-smoke-test";
    private static final String PLACEHOLDER_STORAGE_ENDPOINT =
            "https://object-storage.invalid";

    @Test
    void productionProfileStartsWithSafeNonRoutablePlaceholders() {
        SpringApplication application = new SpringApplication(IkalOpsApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLazyInitialization(true);
        application.setBannerMode(Banner.Mode.OFF);

        try (ConfigurableApplicationContext context = application.run(
                "--spring.profiles.active=production",
                "--spring.main.log-startup-info=false",
                "--spring.autoconfigure.exclude=" + excludedInfrastructureAutoConfigurations(),
                "--DATABASE_URL=" + PLACEHOLDER_DATABASE_URL,
                "--DB_USER=smoke_test_user",
                "--DB_PASSWORD=not-a-secret-smoke-test-placeholder",
                "--OIDC_ISSUER_URI=" + PLACEHOLDER_ISSUER,
                "--OIDC_AUDIENCE=ikal-smoke-test-api",
                "--REDIS_HOST=redis.invalid",
                "--OBJECT_STORAGE_ENDPOINT=" + PLACEHOLDER_STORAGE_ENDPOINT,
                "--OBJECT_STORAGE_BUCKET=ikal-smoke-test",
                "--OBJECT_STORAGE_ACCESS_KEY=smoke-test-reference-only",
                "--OBJECT_STORAGE_SECRET_KEY=smoke-test-reference-only",
                "--CORS_ALLOWED_ORIGINS=https://management.invalid")) {
            Environment environment = context.getEnvironment();

            assertThat(context.isActive()).isTrue();
            assertThat(environment.matchesProfiles("production")).isTrue();
            assertThat(environment.getProperty("ikal.environment.name")).isEqualTo("production");
            assertThat(environment.getProperty("ikal.environment.real-operations", Boolean.class)).isTrue();
            assertThat(environment.getProperty("ikal.security.require-https", Boolean.class)).isTrue();
            assertThat(environment.getProperty("server.error.include-message")).isEqualTo("never");
            assertThat(environment.getProperty("server.error.include-stacktrace")).isEqualTo("never");
            assertThat(environment.getProperty("springdoc.api-docs.enabled", Boolean.class)).isFalse();
            assertThat(environment.getProperty("springdoc.swagger-ui.enabled", Boolean.class)).isFalse();
            assertThat(environment.getProperty("spring.datasource.url")).isEqualTo(PLACEHOLDER_DATABASE_URL);
            assertThat(environment.getProperty("spring.security.oauth2.resourceserver.jwt.issuer-uri"))
                    .isEqualTo(PLACEHOLDER_ISSUER);
            assertThat(environment.getProperty("ikal.object-storage.endpoint"))
                    .isEqualTo(PLACEHOLDER_STORAGE_ENDPOINT);
        }
    }

    private static String excludedInfrastructureAutoConfigurations() {
        return String.join(",",
                DataSourceAutoConfiguration.class.getName(),
                HibernateJpaAutoConfiguration.class.getName(),
                JpaRepositoriesAutoConfiguration.class.getName(),
                FlywayAutoConfiguration.class.getName(),
                RedisAutoConfiguration.class.getName(),
                RedisRepositoriesAutoConfiguration.class.getName());
    }
}
