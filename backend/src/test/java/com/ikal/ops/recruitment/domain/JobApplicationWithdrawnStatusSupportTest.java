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
class JobApplicationWithdrawnStatusSupportTest {

    @Test
    void supportsStableWithdrawnVocabulary() {
        assertThat(JobApplicationStatus.valueOf("WITHDRAWN"))
                .isEqualTo(JobApplicationStatus.WITHDRAWN);
        assertThat(JobApplicationStatus.WITHDRAWN.name())
                .isEqualTo("WITHDRAWN")
                .isEqualTo(JobApplicationStatus.WITHDRAWN.name().toUpperCase(Locale.ROOT));
    }

    @Test
    void applicationCanBeWithdrawnFromEveryActiveStage() {
        for (JobApplication application : new JobApplication[] {
                application(), underReview(), shortlisted(), interviewing()}) {
            application.changeStatus(JobApplicationStatus.WITHDRAWN);

            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
            assertThat(application.getSubmittedAt())
                    .isEqualTo(Instant.parse("2026-07-14T10:00:00Z"));
        }
    }

    @Test
    void finalDecisionCannotBeChangedToWithdrawn() {
        JobApplication accepted = interviewing();
        accepted.changeStatus(JobApplicationStatus.ACCEPTED);
        assertThatThrownBy(() -> accepted.changeStatus(JobApplicationStatus.WITHDRAWN))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("from ACCEPTED")
                .hasMessageContaining("to WITHDRAWN");

        JobApplication rejected = underReview();
        rejected.changeStatus(JobApplicationStatus.REJECTED);
        assertThatThrownBy(() -> rejected.changeStatus(JobApplicationStatus.WITHDRAWN))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("from REJECTED")
                .hasMessageContaining("to WITHDRAWN");
    }

    @Test
    void withdrawnApplicationIsTerminal() {
        for (JobApplicationStatus target : JobApplicationStatus.values()) {
            if (target == JobApplicationStatus.WITHDRAWN) {
                continue;
            }
            JobApplication application = withdrawn();
            assertThatThrownBy(() -> application.changeStatus(target))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("from WITHDRAWN");
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
        }
    }

    @Test
    void repeatedWithdrawnTransitionIsIdempotent() {
        JobApplication application = withdrawn();

        application.changeStatus(JobApplicationStatus.WITHDRAWN);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
    }

    @Test
    void databaseAllowsWithdrawnStatus() throws Exception {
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

    private static JobApplication withdrawn() {
        JobApplication application = application();
        application.changeStatus(JobApplicationStatus.WITHDRAWN);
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
