package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationSubmittedAtTest {

    @Test
    void requiresAndPreservesExactSubmissionTimestamp() {
        Instant submittedAt = Instant.parse("2026-07-14T10:15:30.123456Z");

        JobApplication application = application(submittedAt);

        assertThat(application.getSubmittedAt()).isEqualTo(submittedAt);
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
    }

    @Test
    void rejectsMissingSubmissionTimestamp() {
        assertThatThrownBy(() -> application(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("submittedAt is required");
    }

    @Test
    void preservesOriginalSubmissionTimeAcrossLifecycleChanges() {
        Instant submittedAt = Instant.parse("2026-07-14T10:15:30Z");
        JobApplication application = application(submittedAt);

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        application.changeStatus(JobApplicationStatus.SHORTLISTED);
        application.changeStatus(JobApplicationStatus.INTERVIEW);
        application.changeStatus(JobApplicationStatus.ACCEPTED);

        assertThat(application.getSubmittedAt()).isEqualTo(submittedAt);
    }

    @Test
    void mapsSubmittedAtAsRequiredImmutableTimestamp() throws Exception {
        Column column = JobApplication.class.getDeclaredField("submittedAt")
                .getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("submitted_at");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setSubmittedAt", "changeSubmittedAt");
    }

    @Test
    void repositoryQueriesOrderApplicationsBySubmissionTimeDescending() throws Exception {
        assertThat(JobApplicationRepository.class.getMethod(
                "findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySubmittedAtDesc",
                UUID.class, UUID.class)).isNotNull();
        assertThat(JobApplicationRepository.class.getMethod(
                "findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderBySubmittedAtDesc",
                UUID.class, JobApplicationStatus.class)).isNotNull();
    }

    @Test
    void databaseRequiresAndIndexesSubmissionTimestamp() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("submitted_at TIMESTAMPTZ NOT NULL")
                .contains("ikal_company_id, status, submitted_at DESC")
                .contains("job_post_id, submitted_at DESC");
    }

    private static JobApplication application(Instant submittedAt) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, null, submittedAt);
    }
}
