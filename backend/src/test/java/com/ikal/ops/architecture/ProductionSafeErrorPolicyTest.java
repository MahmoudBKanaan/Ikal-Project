package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

@Tag("unit")
class ProductionSafeErrorPolicyTest {
    @Test
    void productionDisablesEveryDefaultSpringErrorDisclosureChannel() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application-production.yml"));
        Properties production = yaml.getObject();

        assertThat(production)
                .isNotNull()
                .containsEntry("server.error.include-message", "never")
                .containsEntry("server.error.include-binding-errors", "never")
                .containsEntry("server.error.include-stacktrace", "never")
                .containsEntry("server.error.include-exception", false);
        assertThat(production.getProperty("server.error.include-stacktrace"))
                .isNotIn("always", "on_param", "on-param");
    }
}
