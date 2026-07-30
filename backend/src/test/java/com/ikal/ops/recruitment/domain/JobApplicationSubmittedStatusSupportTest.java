package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationSubmittedStatusSupportTest {
    @Test
    void supportsSubmittedAsTheInitialSkbApplicationStatus() {
        assertThat(JobApplicationStatus.values()).startsWith(JobApplicationStatus.SUBMITTED);
        assertThat(JobApplicationStatus.valueOf("SUBMITTED"))
                .isEqualTo(JobApplicationStatus.SUBMITTED);
    }

    @Test
    void submittedUsesStableUppercasePersistenceName() {
        assertThat(JobApplicationStatus.SUBMITTED.name()).isEqualTo("SUBMITTED");
        assertThat(JobApplicationStatus.SUBMITTED.name().toUpperCase(Locale.ROOT))
                .isEqualTo(JobApplicationStatus.SUBMITTED.name());
    }

    @Test
    void enumContainsTheCompleteSkbApplicationStatusVocabulary() {
        assertThat(JobApplicationStatus.values()).containsExactly(
                JobApplicationStatus.SUBMITTED,
                JobApplicationStatus.UNDER_REVIEW,
                JobApplicationStatus.SHORTLISTED,
                JobApplicationStatus.INTERVIEW,
                JobApplicationStatus.ACCEPTED,
                JobApplicationStatus.REJECTED,
                JobApplicationStatus.WITHDRAWN);
    }

    @Test
    void newApplicationIsSubmittedWithRequiredSubmissionTime() {
        Instant submittedAt = Instant.parse("2026-07-14T10:00:00Z");
        JobApplication application = application(submittedAt);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
        assertThat(application.getSubmittedAt()).isEqualTo(submittedAt);
    }

    @Test
    void submittedCanEnterReviewOrBeWithdrawnButCannotSkipWorkflow() {
        JobApplication review = application(Instant.now());
        review.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        assertThat(review.getStatus()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);

        JobApplication withdrawn = application(Instant.now());
        withdrawn.changeStatus(JobApplicationStatus.WITHDRAWN);
        assertThat(withdrawn.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);

        for (JobApplicationStatus invalid : new JobApplicationStatus[] {
                JobApplicationStatus.SHORTLISTED,
                JobApplicationStatus.INTERVIEW,
                JobApplicationStatus.ACCEPTED,
                JobApplicationStatus.REJECTED}) {
            JobApplication application = application(Instant.now());
            assertThatThrownBy(() -> application.changeStatus(invalid))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from SUBMITTED");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
        }
    }

    @Test
    void submittedNoOpIsIdempotentAndCannotBeRestoredAfterProgress() {
        JobApplication application = application(Instant.now());
        application.changeStatus(JobApplicationStatus.SUBMITTED);
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        assertThatThrownBy(() -> application.changeStatus(JobApplicationStatus.SUBMITTED))
                .isInstanceOf(IllegalStateException.class);
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void databaseDefaultsAndConstrainsSubmittedStatus() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED'")
                .contains("'SUBMITTED','UNDER_REVIEW','SHORTLISTED','INTERVIEW'");
    }

    private static JobApplication application(Instant submittedAt) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, null, submittedAt);
    }
}
