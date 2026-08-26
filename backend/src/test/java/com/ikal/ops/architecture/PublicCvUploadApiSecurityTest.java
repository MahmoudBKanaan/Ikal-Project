package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PublicCvUploadApiSecurityTest {
    @Test
    void publicCvUploadIsExplicitlyAllowedWhileDownloadsRemainAuthenticated() throws Exception {
        String security = Files.readString(Path.of("src", "main", "java", "com", "ikal",
                "ops", "security", "SecurityConfig.java"));
        String fileController = Files.readString(Path.of("src", "main", "java", "com", "ikal",
                "ops", "file", "api", "FileController.java"));
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V129__support_public_applicant_cv_upload_tickets.sql"));

        assertThat(security)
                .contains("/api/v1/public/job-applications/cv/upload-request")
                .contains("/api/v1/public/job-applications/cv/upload-request/*/complete")
                .contains(".permitAll()");
        assertThat(fileController)
                .contains("@PostMapping(\"/{id}/download-url\")")
                .contains("@PreAuthorize(\"hasAnyAuthority('file.manage','file.sensitive.download')\")");
        assertThat(migration)
                .contains("public_completion_token_hash VARCHAR(64)")
                .contains("uploaded_by IS NULL")
                .doesNotContain("completion_token VARCHAR");
    }
}
