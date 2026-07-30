package com.ikal.ops.recruitment;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationMigrationTest {

    @Test
    void schemaProtectsTenantScopedApplicantPiiCvAndLifecycleFields() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("CREATE TABLE job_applications")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("job_post_id UUID NOT NULL REFERENCES job_posts(id)")
                .contains("applicant_name VARCHAR(255) NOT NULL")
                .contains("applicant_email VARCHAR(255) NOT NULL")
                .contains("applicant_phone VARCHAR(50) NOT NULL")
                .contains("cv_file_id UUID REFERENCES file_assets(id)")
                .contains("cover_letter TEXT")
                .contains("status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED'")
                .contains("submitted_at TIMESTAMPTZ NOT NULL")
                .contains("ck_job_applications_status")
                .contains("ix_job_applications_company_status_submitted")
                .contains("ix_job_applications_job_post_submitted");
    }
}
