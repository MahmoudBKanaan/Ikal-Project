package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.api.RecruitmentApplicationManagementController;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
class RecruitmentApplicationSearchSecurityTest {
    @Test
    void applicationSearchRequiresStrongPiiPermissionAtHttpAndMethodBoundaries() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops",
                "security", "SecurityConfig.java"));
        var method = java.util.Arrays.stream(RecruitmentApplicationManagementController.class
                        .getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals("search"))
                .findFirst()
                .orElseThrow();

        assertThat(security)
                .contains("HttpMethod.GET, \"/api/v1/recruitment/applications\"")
                .contains(".hasAuthority(\"recruitment.application.read\")");
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('recruitment.application.read')");
    }
}
