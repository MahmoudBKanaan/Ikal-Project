package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ManagementApiAuthenticationCatchAllTest {
    @Test
    void allNonPublicV1ApisRemainBehindAuthenticatedCatchAll() throws Exception {
        String source = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));

        assertThat(source)
                .contains("antMatcher(\"/api/v1/**\")")
                .contains(".authenticated()")
                .contains(".anyRequest()")
                .contains(".denyAll()");
    }
}
