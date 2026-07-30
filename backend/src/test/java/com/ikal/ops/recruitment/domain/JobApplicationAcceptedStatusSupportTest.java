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
class JobApplicationAcceptedStatusSupportTest {

    @Test
    void supportsStableAcceptedVocabulary() {
        assertThat(JobApplicationStatus.valueOf("ACCEPTED"))
                .isEqualTo(JobApplicationStatus.ACCEPTED);
        assertThat(JobApplicationStatus.ACCEPTED.name())
                .isEqualTo("ACCEPTED")
                .isEqualTo(JobApplicationStatus.ACCEPTED.name().toUpperCase(Locale.ROOT));
    }

    @Test
    void interviewedApplicationCanBeAccepted() {
        JobApplication application = interviewing();

        application.changeStatus(JobApplicationStatus.ACCEPTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
        assertThat(application.getSubmittedAt())
                .isEqualTo(Instant.parse("2026-07-14T10:00:00Z"));
    }

    @Test
    void acceptedApplicationIsTerminal() {
        for (JobApplicationStatus target : JobApplicationStatus.values()) {
            if (target == JobApplicationStatus.ACCEPTED) {
                continue;
            }
            JobApplication application = accepted();
            assertThatThrownBy(() -> application.changeStatus(target))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from ACCEPTED");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
        }
    }

    @Test
    void acceptanceCannotBeReachedBeforeInterview() {
        for (JobApplication application : new JobApplication[] {
                application(), underReview(), shortlisted()}) {
            assertThatThrownBy(() -> application.changeStatus(JobApplicationStatus.ACCEPTED))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("to ACCEPTED");
            assertThat(application.getStatus()).isNotEqualTo(JobApplicationStatus.ACCEPTED);
        }
    }

    @Test
    void repeatedAcceptedTransitionIsIdempotent() {
        JobApplication application = accepted();

        application.changeStatus(JobApplicationStatus.ACCEPTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
    }

    @Test
    void databaseAllowsAcceptedStatus() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("ck_job_applications_status")
                .contains("'INTERVIEW',")
                .contains("'ACCEPTED','REJECTED','WITHDRAWN'");
    }

    private static JobApplication accepted() {
        JobApplication application = interviewing();
        application.changeStatus(JobApplicationStatus.ACCEPTED);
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
