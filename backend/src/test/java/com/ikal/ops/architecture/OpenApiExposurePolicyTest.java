package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OpenApiExposurePolicyTest {
    @Test
    void onlyPublicContractIsAnonymousAndInternalDocumentationRequiresAuthentication() throws IOException {
        String source = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "security", "SecurityConfig.java"),
                StandardCharsets.UTF_8);

        assertThat(source)
                .contains("/api-docs/ikal-public-api-v1")
                .contains("/api-docs/**")
                .contains("/swagger-ui/**")
                .contains(".authenticated()");
    }
}
