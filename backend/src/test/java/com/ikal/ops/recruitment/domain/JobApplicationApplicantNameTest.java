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
class JobApplicationApplicantNameTest {

    @Test
    void trimsAndPreservesArabicDiacriticsMixedScriptAndPunctuation() {
        String name = " نُور الهُدى Al-Otaibi بنت عبدالله ";

        JobApplication application = application(name);

        assertThat(application.getApplicantName())
                .isEqualTo("نُور الهُدى Al-Otaibi بنت عبدالله");
        assertThat(application.getApplicantName()).contains("نُور", "Al-Otaibi");
    }

    @Test
    void requiresApplicantName() {
        assertInvalid(null, "applicantName is required");
        assertInvalid("", "applicantName is required");
        assertInvalid("   ", "applicantName is required");
    }

    @Test
    void enforcesUnicodeCodePointLimitAndRejectsUnsafeNames() {
        String maximum = "😀".repeat(255);
        JobApplication application = application(maximum);
        assertThat(application.getApplicantName().codePointCount(
                0, application.getApplicantName().length())).isEqualTo(255);

        assertInvalid("😀".repeat(256), "applicantName is invalid");
        assertInvalid("Bad\u0000Name", "applicantName is invalid");
        assertInvalid("<script>alert(1)</script>", "applicantName is invalid");
        assertInvalid("<img src=x onerror=alert(1)>", "applicantName is invalid");
    }

    @Test
    void mapsApplicantNameAsRequiredImmutablePii() throws Exception {
        Column column = JobApplication.class.getDeclaredField("applicantName")
                .getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("applicant_name");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setApplicantName", "changeApplicantName");
    }

    @Test
    void databaseRequiresNonblankApplicantName() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("applicant_name VARCHAR(255) NOT NULL")
                .contains("ck_job_applications_name_not_blank")
                .contains("btrim(applicant_name) <> ''");
    }

    private static void assertInvalid(String name, String message) {
        assertThatThrownBy(() -> application(name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobApplication application(String name) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), name,
                "applicant@example.com", "+966500000000", null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
