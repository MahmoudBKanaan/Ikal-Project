package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PublicMenuApiSecurityTest {

    @Test
    void publicMenuRoutesAreGetOnlyAndExplicitlyPermitted() throws Exception {
        String security = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "security",
                "SecurityConfig.java"));
        String controller = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "api",
                "PublicMenuController.java"));

        assertThat(security)
                .contains("antMatcher(HttpMethod.GET, \"/api/v1/public/**\")")
                .contains(".permitAll()");
        assertThat(controller)
                .contains("@RequestMapping(\"/api/v1/public\")")
                .contains("@GetMapping(\"/brands\")")
                .contains("@GetMapping(\"/brands/{brandCode}\")")
                .contains("@GetMapping(\"/brands/{brandCode}/menu\")")
                .contains("@GetMapping(\"/menu-items/{id}\")")
                .doesNotContain("@PostMapping")
                .doesNotContain("CurrentUser");
    }
}
