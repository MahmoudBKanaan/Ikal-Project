package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobApplicationApplicantEmailTest {

    @Test
    void trimsAndNormalizesEmailForStableContactAndLookup() {
        JobApplication application = application(" Applicant.Careers+Riyadh@Example.COM ");

        assertThat(application.getApplicantEmail())
                .isEqualTo("applicant.careers+riyadh@example.com");
    }

    @Test
    void acceptsSupportedEmailSyntax() {
        assertThat(application("candidate_1@example.co.uk").getApplicantEmail())
                .isEqualTo("candidate_1@example.co.uk");
        assertThat(application("first.last+jobs@careers.example.sa").getApplicantEmail())
                .isEqualTo("first.last+jobs@careers.example.sa");
    }

    @Test
    void requiresSyntacticallyValidEmail() {
        assertInvalid(null, "applicantEmail is required");
        assertInvalid(" ", "applicantEmail is required");
        assertInvalid("candidate", "applicantEmail is invalid");
        assertInvalid("candidate@localhost", "applicantEmail is invalid");
        assertInvalid("@example.com", "applicantEmail is invalid");
        assertInvalid("candidate example@example.com", "applicantEmail is invalid");
    }

    @Test
    void rejectsOverlongControlAndDangerousEmailContent() {
        String overlong = "a".repeat(244) + "@example.com";
        assertThat(overlong).hasSizeGreaterThan(255);
        assertInvalid(overlong, "applicantEmail is invalid");
        assertInvalid("candidate\u0000@example.com", "applicantEmail is invalid");
        assertInvalid("<script>@example.com", "applicantEmail is invalid");
    }

    @Test
    void mapsApplicantEmailAsRequiredImmutablePii() throws Exception {
        Column column = JobApplication.class.getDeclaredField("applicantEmail")
                .getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("applicant_email");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setApplicantEmail", "changeApplicantEmail");
    }

    @Test
    void databaseRequiresAndIndexesNormalizedApplicantEmail() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("applicant_email VARCHAR(255) NOT NULL")
                .contains("ck_job_applications_email_not_blank")
                .contains("btrim(applicant_email) <> ''")
                .contains("CREATE INDEX ix_job_applications_email")
                .contains("lower(applicant_email)");
    }

    private static void assertInvalid(String email, String message) {
        assertThatThrownBy(() -> application(email))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobApplication application(String email) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                email, "+966500000000", null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
