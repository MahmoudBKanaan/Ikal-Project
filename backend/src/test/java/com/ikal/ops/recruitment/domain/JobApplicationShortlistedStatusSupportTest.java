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
class JobApplicationShortlistedStatusSupportTest {

    @Test
    void supportsStableShortlistedVocabulary() {
        assertThat(JobApplicationStatus.valueOf("SHORTLISTED"))
                .isEqualTo(JobApplicationStatus.SHORTLISTED);
        assertThat(JobApplicationStatus.SHORTLISTED.name())
                .isEqualTo("SHORTLISTED")
                .isEqualTo(JobApplicationStatus.SHORTLISTED.name().toUpperCase(Locale.ROOT));
    }

    @Test
    void reviewedApplicationCanBeShortlisted() {
        JobApplication application = underReview();

        application.changeStatus(JobApplicationStatus.SHORTLISTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SHORTLISTED);
        assertThat(application.getSubmittedAt())
                .isEqualTo(Instant.parse("2026-07-14T10:00:00Z"));
    }

    @Test
    void shortlistCanMoveToInterviewRejectOrWithdraw() {
        JobApplication interview = shortlisted();
        interview.changeStatus(JobApplicationStatus.INTERVIEW);
        assertThat(interview.getStatus()).isEqualTo(JobApplicationStatus.INTERVIEW);

        JobApplication rejected = shortlisted();
        rejected.changeStatus(JobApplicationStatus.REJECTED);
        assertThat(rejected.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);

        JobApplication withdrawn = shortlisted();
        withdrawn.changeStatus(JobApplicationStatus.WITHDRAWN);
        assertThat(withdrawn.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
    }

    @Test
    void shortlistCannotBacktrackOrSkipDirectlyToAcceptance() {
        for (JobApplicationStatus invalid : new JobApplicationStatus[] {
                JobApplicationStatus.SUBMITTED,
                JobApplicationStatus.UNDER_REVIEW,
                JobApplicationStatus.ACCEPTED}) {
            JobApplication application = shortlisted();
            assertThatThrownBy(() -> application.changeStatus(invalid))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from SHORTLISTED");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SHORTLISTED);
        }
    }

    @Test
    void repeatedShortlistedTransitionIsIdempotent() {
        JobApplication application = shortlisted();

        application.changeStatus(JobApplicationStatus.SHORTLISTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SHORTLISTED);
    }

    @Test
    void databaseAllowsShortlistedStatus() throws Exception {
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

    private static JobApplication shortlisted() {
        JobApplication application = underReview();
        application.changeStatus(JobApplicationStatus.SHORTLISTED);
        return application;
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
