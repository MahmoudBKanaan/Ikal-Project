package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PublicContentApiSecurityTest {

    @Test
    void publicContentLookupsAreGetOnlyAndCoveredByAnonymousPublicSecurityRule() throws Exception {
        String security = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "security",
                "SecurityConfig.java"));
        String controller = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "content", "api",
                "PublicContentController.java"));

        assertThat(security)
                .contains("antMatcher(HttpMethod.GET, \"/api/v1/public/**\")")
                .contains(".permitAll()");
        assertThat(controller)
                .contains("@RequestMapping(\"/api/v1/public\")")
                .contains("@GetMapping(\"/pages/{slug}\")")
                .contains("@GetMapping(\"/legal-documents\")")
                .contains("@GetMapping(\"/legal-documents/{type}\")")
                .doesNotContain("@PostMapping", "@PatchMapping", "@DeleteMapping")
                .doesNotContain("CurrentUser");
    }
}
