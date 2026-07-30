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
class JobApplicationUnderReviewStatusSupportTest {

    @Test
    void supportsStableUnderReviewVocabulary() {
        assertThat(JobApplicationStatus.valueOf("UNDER_REVIEW"))
                .isEqualTo(JobApplicationStatus.UNDER_REVIEW);
        assertThat(JobApplicationStatus.UNDER_REVIEW.name())
                .isEqualTo("UNDER_REVIEW")
                .isEqualTo(JobApplicationStatus.UNDER_REVIEW.name().toUpperCase(Locale.ROOT));
    }

    @Test
    void submittedApplicationCanEnterReview() {
        JobApplication application = application();

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
        assertThat(application.getSubmittedAt())
                .isEqualTo(Instant.parse("2026-07-14T10:00:00Z"));
    }

    @Test
    void reviewCanShortlistRejectOrWithdraw() {
        JobApplication shortlisted = underReview();
        shortlisted.changeStatus(JobApplicationStatus.SHORTLISTED);
        assertThat(shortlisted.getStatus()).isEqualTo(JobApplicationStatus.SHORTLISTED);

        JobApplication rejected = underReview();
        rejected.changeStatus(JobApplicationStatus.REJECTED);
        assertThat(rejected.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);

        JobApplication withdrawn = underReview();
        withdrawn.changeStatus(JobApplicationStatus.WITHDRAWN);
        assertThat(withdrawn.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
    }

    @Test
    void reviewCannotBacktrackOrSkipToInterviewOrAcceptance() {
        for (JobApplicationStatus invalid : new JobApplicationStatus[] {
                JobApplicationStatus.SUBMITTED,
                JobApplicationStatus.INTERVIEW,
                JobApplicationStatus.ACCEPTED}) {
            JobApplication application = underReview();
            assertThatThrownBy(() -> application.changeStatus(invalid))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from UNDER_REVIEW");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
        }
    }

    @Test
    void repeatedUnderReviewTransitionIsIdempotent() {
        JobApplication application = underReview();

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void databaseAllowsUnderReviewStatus() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("ck_job_applications_status")
                .contains("'SUBMITTED','UNDER_REVIEW','SHORTLISTED','INTERVIEW'");
    }

    private static JobApplication underReview() {
        JobApplication application = application();
        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        return application;
    }

    private static JobApplication application() {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
