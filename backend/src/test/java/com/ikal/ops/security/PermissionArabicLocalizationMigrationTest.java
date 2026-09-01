package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PermissionArabicLocalizationMigrationTest {

    private static final String MIGRATION =
            "db/migration/V259__localize_complete_permission_catalogue_arabic.sql";

    @Test
    void migrationChangesOnlyPermissionDisplayMetadataAndEnforcesCompleteArabicCoverage() throws IOException {
        String sql = migrationSql().toLowerCase();

        assertThat(sql)
                .contains("update permissions permission")
                .contains("set description_ar = localized.description_ar")
                .contains("every active permission must have a non-blank arabic description")
                .doesNotContain("update role_permissions")
                .doesNotContain("set code =")
                .doesNotContain("set domain =")
                .doesNotContain("set resource =")
                .doesNotContain("set action =");
    }

    @Test
    void migrationPreservesExistingCuratedArabicDescriptions() throws IOException {
        assertThat(migrationSql())
                .contains("permission.description_ar IS NULL OR btrim(permission.description_ar) = ''");
    }

    private String migrationSql() throws IOException {
        ClassLoader loader = PermissionArabicLocalizationMigrationTest.class.getClassLoader();
        try (InputStream stream = loader.getResourceAsStream(MIGRATION)) {
            assertThat(stream).as("permission Arabic localization migration").isNotNull();
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
