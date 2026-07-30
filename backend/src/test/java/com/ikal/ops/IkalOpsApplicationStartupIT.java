package com.ikal.ops;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.flyway.FlywayAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;

@Tag("integration")
class IkalOpsApplicationStartupIT {

    @Test
    void applicationStartsWithInfrastructureAdaptersDisabled() {
        SpringApplication application = new SpringApplication(IkalOpsApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setLazyInitialization(true);
        application.setBannerMode(Banner.Mode.OFF);
        application.setDefaultProperties(Map.of(
                "spring.profiles.active", "test",
                "spring.main.log-startup-info", "false",
                "spring.autoconfigure.exclude", String.join(",",
                        DataSourceAutoConfiguration.class.getName(),
                        HibernateJpaAutoConfiguration.class.getName(),
                        JpaRepositoriesAutoConfiguration.class.getName(),
                        FlywayAutoConfiguration.class.getName(),
                        RedisAutoConfiguration.class.getName(),
                        RedisRepositoriesAutoConfiguration.class.getName())));

        try (ConfigurableApplicationContext context = application.run()) {
            assertThat(context.isActive()).isTrue();
            assertThat(context.containsBeanDefinition("ikalOpsApplication")).isTrue();
            assertThat(context.getEnvironment().getProperty("spring.application.name"))
                    .isEqualTo("ikal-ops-backend");
        }
    }
}
