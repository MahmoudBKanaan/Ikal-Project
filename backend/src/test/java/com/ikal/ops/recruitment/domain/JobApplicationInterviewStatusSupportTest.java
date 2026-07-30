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
class JobApplicationInterviewStatusSupportTest {

    @Test
    void supportsStableInterviewVocabulary() {
        assertThat(JobApplicationStatus.valueOf("INTERVIEW"))
                .isEqualTo(JobApplicationStatus.INTERVIEW);
        assertThat(JobApplicationStatus.INTERVIEW.name())
                .isEqualTo("INTERVIEW")
                .isEqualTo(JobApplicationStatus.INTERVIEW.name().toUpperCase(Locale.ROOT));
    }

    @Test
    void shortlistedApplicationCanMoveToInterview() {
        JobApplication application = shortlisted();

        application.changeStatus(JobApplicationStatus.INTERVIEW);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.INTERVIEW);
        assertThat(application.getSubmittedAt())
                .isEqualTo(Instant.parse("2026-07-14T10:00:00Z"));
    }

    @Test
    void interviewCanMoveToAcceptedRejectedOrWithdrawn() {
        JobApplication accepted = interviewing();
        accepted.changeStatus(JobApplicationStatus.ACCEPTED);
        assertThat(accepted.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);

        JobApplication rejected = interviewing();
        rejected.changeStatus(JobApplicationStatus.REJECTED);
        assertThat(rejected.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);

        JobApplication withdrawn = interviewing();
        withdrawn.changeStatus(JobApplicationStatus.WITHDRAWN);
        assertThat(withdrawn.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
    }

    @Test
    void interviewCannotBacktrackToEarlierWorkflowStates() {
        for (JobApplicationStatus invalid : new JobApplicationStatus[] {
                JobApplicationStatus.SUBMITTED,
                JobApplicationStatus.UNDER_REVIEW,
                JobApplicationStatus.SHORTLISTED}) {
            JobApplication application = interviewing();
            assertThatThrownBy(() -> application.changeStatus(invalid))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from INTERVIEW");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.INTERVIEW);
        }
    }

    @Test
    void repeatedInterviewTransitionIsIdempotent() {
        JobApplication application = interviewing();

        application.changeStatus(JobApplicationStatus.INTERVIEW);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.INTERVIEW);
    }

    @Test
    void databaseAllowsInterviewStatus() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("ck_job_applications_status")
                .contains("'SHORTLISTED','INTERVIEW',")
                .contains("'ACCEPTED','REJECTED','WITHDRAWN'");
    }

    private static JobApplication interviewing() {
        JobApplication application = shortlisted();
        application.changeStatus(JobApplicationStatus.INTERVIEW);
        return application;
    }

    private static JobApplication shortlisted() {
        JobApplication application = application();
        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        application.changeStatus(JobApplicationStatus.SHORTLISTED);
        return application;
    }

    private static JobApplication application() {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
