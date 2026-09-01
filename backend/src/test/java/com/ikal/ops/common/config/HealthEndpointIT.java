package com.ikal.ops.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.actuate.autoconfigure.health.HealthEndpointAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.security.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.actuate.health.HealthComponent;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootTest(
        classes = HealthEndpointIT.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "management.endpoints.web.exposure.include=health",
                "management.endpoint.health.probes.enabled=true",
                "management.health.redis.enabled=false",
                "management.health.mail.enabled=false",
                "management.endpoint.health.show-details=always"
        })
class HealthEndpointIT {

    @Autowired
    private HealthEndpoint healthEndpoint;

    @Test
    void actuatorHealthEndpointReturnsUpStatus() {
        HealthComponent health = healthEndpoint.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void actuatorLivenessHealthGroupReturnsUpStatus() {
        HealthComponent health = healthEndpoint.healthForPath("liveness");

        assertThat(health.getStatus()).isEqualTo(Status.UP);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            FlywayAutoConfiguration.class,
            SecurityAutoConfiguration.class,
            SecurityFilterAutoConfiguration.class,
            OAuth2ResourceServerAutoConfiguration.class,
            ManagementWebSecurityAutoConfiguration.class
    })
    @Import({
            HealthEndpointAutoConfiguration.class
    })
    static class TestApplication {

        @Bean
        IkalApplicationHealthIndicator ikalApplicationHealthIndicator() {
            return new IkalApplicationHealthIndicator();
        }
    }
}
