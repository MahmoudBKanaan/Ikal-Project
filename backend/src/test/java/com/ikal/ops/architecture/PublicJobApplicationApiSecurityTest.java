package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PublicJobApplicationApiSecurityTest {

    @Test
    void submissionIsExplicitlyAnonymousAndDoesNotAcceptServerOwnedFields() throws Exception {
        String security = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "security",
                "SecurityConfig.java"));
        String controller = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "recruitment", "api",
                "PublicJobApplicationController.java"));
        String request = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "recruitment", "dto",
                "PublicJobApplicationRequest.java"));

        assertThat(security)
                .contains("HttpMethod.POST, \"/api/v1/public/job-applications\"")
                .contains(".permitAll()");
        assertThat(controller)
                .contains("@RequestMapping(\"/api/v1/public/job-applications\")")
                .contains("@PostMapping")
                .doesNotContain("CurrentUser");
        String requestWithoutComments = request.replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)//.*$", "");
        assertThat(requestWithoutComments)
                .doesNotContain("ikalCompanyId", "status", "submittedAt");
    }
}
