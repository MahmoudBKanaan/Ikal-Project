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

@Tag("unit")
class ConditionalCsrfProtectionTest {

    @Test
    void statelessBearerModeIsDefaultAndCookieSessionModeEnablesCsrf() throws IOException {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        Properties properties = yaml.getObject();
        String security = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "security", "SecurityConfig.java"),
                StandardCharsets.UTF_8);

        assertThat(properties)
                .isNotNull()
                .containsEntry("ikal.security.cookie-sessions-enabled", "${COOKIE_SESSIONS_ENABLED:false}");
        assertThat(security)
                .contains("if (cookieSessionsEnabled)")
                .contains("CookieCsrfTokenRepository.withHttpOnlyFalse()")
                .contains("SessionCreationPolicy.IF_REQUIRED")
                .contains("http.csrf(AbstractHttpConfigurer::disable)")
                .contains("session.sessionCreationPolicy(STATELESS)");
    }
}
