package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ContentPageMigrationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V93__create_content_pages.sql");

    @Test
    void createsSkbPageSchemaWithUniqueSlugAndPublicationConstraints() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE pages")
                .contains("id UUID PRIMARY KEY")
                .contains("slug VARCHAR(160) NOT NULL")
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("page_type VARCHAR(50) NOT NULL")
                .contains("published_at TIMESTAMPTZ")
                .contains("CONSTRAINT uk_pages_slug UNIQUE (slug)")
                .contains("ck_pages_page_type_valid")
                .contains("ck_pages_status_valid")
                .contains("ck_pages_published_at_required")
                .contains("status = 'DRAFT' AND published_at IS NULL")
                .contains("status = 'PUBLISHED' AND published_at IS NOT NULL")
                .contains("version BIGINT NOT NULL DEFAULT 0");
    }
}
