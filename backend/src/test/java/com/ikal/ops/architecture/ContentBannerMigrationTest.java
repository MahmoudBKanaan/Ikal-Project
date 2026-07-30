package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContentBannerMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V95__create_content_banners.sql");

    @Test
    void createsBilingualBannerSchemaWithNullableBrandAndTarget() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE banners")
                .contains("brand_id UUID REFERENCES brands(id)")
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("image_file_id VARCHAR(255) NOT NULL")
                .contains("target_url VARCHAR(2048)")
                .contains("ck_banners_status_valid")
                .contains("ix_banners_brand_id_status")
                .contains("version BIGINT NOT NULL DEFAULT 0");
    }
}
