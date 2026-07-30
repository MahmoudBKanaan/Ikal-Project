package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class LegalEntityCertificateDownloadPermissionTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V91__seed_legal_entity_certificate_read_permission.sql");

    @Test
    void seedsScopedCertificateReadWithoutSystemAdminGrant() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("'legal_entity.certificate.read'")
                .contains("'legal_entity',")
                .contains("'certificate',")
                .contains("'read',")
                .contains("role.code = 'ceo'")
                .doesNotContain("role.code = 'system.admin'");
    }
}
