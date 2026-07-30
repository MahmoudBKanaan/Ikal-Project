package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.file.service.SignedDownloadService;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class CvDownloadPermissionTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V89__seed_recruitment_application_read_permission.sql");

    @Test
    void seedsSkbCvReadPermissionWithoutGrantingSystemAdmin() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("'recruitment.application.read'")
                .contains("'recruitment',")
                .contains("'application',")
                .contains("role.code = 'ceo'")
                .doesNotContain("system.admin");
    }

    @Test
    void signedDownloadRequiresAuthenticatedCurrentUser() throws Exception {
        assertThat(SignedDownloadService.class
                .getDeclaredMethod(
                        "createAfterAuthorization",
                        com.ikal.ops.file.domain.FileAsset.class,
                        com.ikal.ops.security.CurrentUser.class)
                .getReturnType()).isEqualTo(com.ikal.ops.file.dto.SignedDownloadUrl.class);
    }
}
