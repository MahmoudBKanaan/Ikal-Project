package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicApiRateLimitRegistrationTest {
    @Test
    void everyPublicApiRouteIsCoveredBySharedRateLimitInterceptor() throws Exception {
        String source = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "common", "ratelimit", "PublicApiRateLimitWebMvcConfig.java"));

        assertThat(source)
                .contains("registry.addInterceptor(interceptor)")
                .contains("addPathPatterns(\"/api/v1/public/**\")");
    }
}
