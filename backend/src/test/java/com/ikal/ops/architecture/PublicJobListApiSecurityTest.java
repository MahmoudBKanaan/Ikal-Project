package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PublicJobListApiSecurityTest {

    @Test
    void publicJobListIsGetOnlyAndCoveredByAnonymousPublicSecurityRule() throws Exception {
        String security = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "security",
                "SecurityConfig.java"));
        String controller = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "recruitment", "api",
                "PublicJobController.java"));

        assertThat(security)
                .contains("antMatcher(HttpMethod.GET, \"/api/v1/public/**\")")
                .contains(".permitAll()");
        assertThat(controller)
                .contains("@RequestMapping(\"/api/v1/public/jobs\")")
                .contains("@GetMapping")
                .contains("@GetMapping(\"/{id}\")")
                .doesNotContain("@PostMapping", "@PatchMapping", "@DeleteMapping")
                .doesNotContain("CurrentUser");
    }
}
