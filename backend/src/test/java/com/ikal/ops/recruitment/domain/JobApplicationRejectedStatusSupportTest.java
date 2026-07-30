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
class JobApplicationRejectedStatusSupportTest {

    @Test
    void supportsStableRejectedVocabulary() {
        assertThat(JobApplicationStatus.valueOf("REJECTED"))
                .isEqualTo(JobApplicationStatus.REJECTED);
        assertThat(JobApplicationStatus.REJECTED.name())
                .isEqualTo("REJECTED")
                .isEqualTo(JobApplicationStatus.REJECTED.name().toUpperCase(Locale.ROOT));
    }

    @Test
    void reviewedShortlistedOrInterviewedApplicationCanBeRejected() {
        for (JobApplication application : new JobApplication[] {
                underReview(), shortlisted(), interviewing()}) {
            application.changeStatus(JobApplicationStatus.REJECTED);

            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);
            assertThat(application.getSubmittedAt())
                    .isEqualTo(Instant.parse("2026-07-14T10:00:00Z"));
        }
    }

    @Test
    void submittedApplicationCannotSkipReviewAndBecomeRejected() {
        JobApplication application = application();

        assertThatThrownBy(() -> application.changeStatus(JobApplicationStatus.REJECTED))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("from SUBMITTED")
                .hasMessageContaining("to REJECTED");
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
    }

    @Test
    void rejectedApplicationIsTerminal() {
        for (JobApplicationStatus target : JobApplicationStatus.values()) {
            if (target == JobApplicationStatus.REJECTED) {
                continue;
            }
            JobApplication application = rejected();
            assertThatThrownBy(() -> application.changeStatus(target))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from REJECTED");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);
        }
    }

    @Test
    void repeatedRejectedTransitionIsIdempotent() {
        JobApplication application = rejected();

        application.changeStatus(JobApplicationStatus.REJECTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);
    }

    @Test
    void databaseAllowsRejectedStatus() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("ck_job_applications_status")
                .contains("'ACCEPTED','REJECTED','WITHDRAWN'");
    }

    private static JobApplication rejected() {
        JobApplication application = underReview();
        application.changeStatus(JobApplicationStatus.REJECTED);
        return application;
    }

    private static JobApplication interviewing() {
        JobApplication application = shortlisted();
        application.changeStatus(JobApplicationStatus.INTERVIEW);
        return application;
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
