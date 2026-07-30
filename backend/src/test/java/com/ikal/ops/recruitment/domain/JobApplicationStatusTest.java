package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationStatusTest {

    @Test
    void definesExactlyTheSkbApplicationStatusesAndStartsSubmitted() {
        assertThat(JobApplicationStatus.values()).containsExactly(
                JobApplicationStatus.SUBMITTED,
                JobApplicationStatus.UNDER_REVIEW,
                JobApplicationStatus.SHORTLISTED,
                JobApplicationStatus.INTERVIEW,
                JobApplicationStatus.ACCEPTED,
                JobApplicationStatus.REJECTED,
                JobApplicationStatus.WITHDRAWN);
        assertThat(application().getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);
    }

    @Test
    void supportsSuccessfulReviewToAcceptanceWorkflow() {
        JobApplication application = application();

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        application.changeStatus(JobApplicationStatus.SHORTLISTED);
        application.changeStatus(JobApplicationStatus.INTERVIEW);
        application.changeStatus(JobApplicationStatus.ACCEPTED);

        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.ACCEPTED);
    }

    @Test
    void supportsRejectionAtReviewShortlistOrInterview() {
        JobApplication review = application();
        review.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        review.changeStatus(JobApplicationStatus.REJECTED);

        JobApplication shortlist = application();
        shortlist.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        shortlist.changeStatus(JobApplicationStatus.SHORTLISTED);
        shortlist.changeStatus(JobApplicationStatus.REJECTED);

        JobApplication interview = application();
        interview.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        interview.changeStatus(JobApplicationStatus.SHORTLISTED);
        interview.changeStatus(JobApplicationStatus.INTERVIEW);
        interview.changeStatus(JobApplicationStatus.REJECTED);

        assertThat(review.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);
        assertThat(shortlist.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);
        assertThat(interview.getStatus()).isEqualTo(JobApplicationStatus.REJECTED);
    }

    @Test
    void supportsWithdrawalBeforeOutcomeAndKeepsOutcomesTerminal() {
        for (JobApplicationStatus stage : new JobApplicationStatus[] {
                JobApplicationStatus.SUBMITTED,
                JobApplicationStatus.UNDER_REVIEW,
                JobApplicationStatus.SHORTLISTED,
                JobApplicationStatus.INTERVIEW}) {
            JobApplication application = atStage(stage);
            application.changeStatus(JobApplicationStatus.WITHDRAWN);
            assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.WITHDRAWN);
            assertTerminal(application);
        }

        assertTerminal(atStage(JobApplicationStatus.ACCEPTED));
        assertTerminal(atStage(JobApplicationStatus.REJECTED));
    }

    @Test
    void rejectsSkippedBackwardAndNullTransitionsWithoutPartialMutation() {
        JobApplication application = application();

        assertThatThrownBy(() -> application.changeStatus(JobApplicationStatus.ACCEPTED))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> application.changeStatus(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.SUBMITTED);

        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        assertThatThrownBy(() -> application.changeStatus(JobApplicationStatus.SUBMITTED))
                .isInstanceOf(IllegalStateException.class);
        assertThat(application.getStatus()).isEqualTo(JobApplicationStatus.UNDER_REVIEW);
    }

    @Test
    void persistsStatusByNameAndExposesTenantScopedStatusSearch() throws Exception {
        var field = JobApplication.class.getDeclaredField("status");
        Enumerated enumerated = field.getAnnotation(Enumerated.class);
        Column column = field.getAnnotation(Column.class);
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
        assertThat(column.name()).isEqualTo("status");
        assertThat(column.nullable()).isFalse();
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setStatus");
        assertThat(JobApplicationRepository.class.getMethod(
                "findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderBySubmittedAtDesc",
                UUID.class, JobApplicationStatus.class)).isNotNull();
    }

    @Test
    void databaseConstraintMatchesCompleteStatusSet() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED'")
                .contains("ck_job_applications_status")
                .contains("'SUBMITTED','UNDER_REVIEW','SHORTLISTED','INTERVIEW'")
                .contains("'ACCEPTED','REJECTED','WITHDRAWN'");
    }

    private static void assertTerminal(JobApplication application) {
        JobApplicationStatus terminal = application.getStatus();
        for (JobApplicationStatus target : JobApplicationStatus.values()) {
            if (target == terminal) {
                application.changeStatus(target);
            } else {
                assertThatThrownBy(() -> application.changeStatus(target))
                        .isInstanceOf(IllegalStateException.class);
            }
            assertThat(application.getStatus()).isEqualTo(terminal);
        }
    }

    private static JobApplication atStage(JobApplicationStatus stage) {
        JobApplication application = application();
        if (stage == JobApplicationStatus.SUBMITTED) return application;
        application.changeStatus(JobApplicationStatus.UNDER_REVIEW);
        if (stage == JobApplicationStatus.UNDER_REVIEW) return application;
        if (stage == JobApplicationStatus.REJECTED) {
            application.changeStatus(JobApplicationStatus.REJECTED);
            return application;
        }
        application.changeStatus(JobApplicationStatus.SHORTLISTED);
        if (stage == JobApplicationStatus.SHORTLISTED) return application;
        application.changeStatus(JobApplicationStatus.INTERVIEW);
        if (stage == JobApplicationStatus.INTERVIEW) return application;
        application.changeStatus(JobApplicationStatus.ACCEPTED);
        return application;
    }

    private static JobApplication application() {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
