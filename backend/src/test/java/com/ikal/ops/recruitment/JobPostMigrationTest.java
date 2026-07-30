package com.ikal.ops.recruitment;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostMigrationTest {

    @Test
    void schemaEnforcesBilingualSearchableTenantScopedJobPostLifecycle() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("CREATE TABLE job_posts")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("description_en TEXT NOT NULL")
                .contains("description_ar TEXT NOT NULL")
                .contains("requirements_en TEXT NOT NULL")
                .contains("requirements_ar TEXT NOT NULL")
                .contains("normalized_search_text TEXT NOT NULL")
                .contains("ck_job_posts_job_type")
                .contains("ck_job_posts_status")
                .contains("ck_job_posts_lifecycle")
                .contains("ix_job_posts_public")
                .contains("ix_job_posts_normalized_search_text");
    }
}
