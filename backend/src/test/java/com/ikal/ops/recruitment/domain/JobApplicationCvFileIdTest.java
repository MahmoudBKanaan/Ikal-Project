package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationCvFileIdTest {

    @Test
    void allowsApplicationWithoutCvFile() {
        JobApplication application = application(null);

        assertThat(application.getCvFileId()).isNull();
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
    }

    @Test
    void preservesOpaqueCvFileUuidWithoutExposingStorageDetails() {
        UUID cvFileId = UUID.randomUUID();
        JobApplication application = application(cvFileId);

        assertThat(application.getCvFileId()).isEqualTo(cvFileId);
        assertThat(JobApplication.class.getDeclaredFields())
                .extracting(java.lang.reflect.Field::getName)
                .doesNotContain("cvStorageKey", "cvUrl", "cvFilename", "cvContent");
    }

    @Test
    void mapsCvFileIdAsNullableImmutableReference() throws Exception {
        var field = JobApplication.class.getDeclaredField("cvFileId");
        Column column = field.getAnnotation(Column.class);

        assertThat(field.getType()).isEqualTo(UUID.class);
        assertThat(column.name()).isEqualTo("cv_file_id");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isFalse();
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setCvFileId", "changeCvFileId");
    }

    @Test
    void databaseKeepsCvOptionalAndReferencesPrivateFileAsset() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("cv_file_id UUID REFERENCES file_assets(id)")
                .doesNotContain("cv_file_id UUID NOT NULL")
                .doesNotContain("cv_url", "cv_storage_key", "cv_content");
    }

    private static JobApplication application(UUID cvFileId) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", cvFileId, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
