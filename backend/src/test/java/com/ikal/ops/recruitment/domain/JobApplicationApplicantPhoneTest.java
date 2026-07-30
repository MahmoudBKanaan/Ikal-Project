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
class JobApplicationApplicantPhoneTest {

    @Test
    void trimsAndPreservesCommonInternationalDisplayFormats() {
        assertThat(application(" +966 50 123 4567 ").getApplicantPhone())
                .isEqualTo("+966 50 123 4567");
        assertThat(application("+1 (415) 555-2671").getApplicantPhone())
                .isEqualTo("+1 (415) 555-2671");
        assertThat(application("00966-50-123-4567").getApplicantPhone())
                .isEqualTo("00966-50-123-4567");
    }

    @Test
    void acceptsAndPreservesArabicIndicAndExtendedArabicIndicDigits() {
        assertThat(application("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧").getApplicantPhone())
                .isEqualTo("+٩٦٦ ٥٠ ١٢٣ ٤٥٦٧");
        assertThat(application("+۹۶۶ ۵۰ ۱۲۳ ۴۵۶۷").getApplicantPhone())
                .isEqualTo("+۹۶۶ ۵۰ ۱۲۳ ۴۵۶۷");
    }

    @Test
    void requiresPlausiblePhoneAndRejectsTextOrMalformedPlus() {
        assertInvalid(null, "applicantPhone is required");
        assertInvalid(" ", "applicantPhone is required");
        assertInvalid("123456", "applicantPhone is invalid");
        assertInvalid("1234567890123456", "applicantPhone is invalid");
        assertInvalid("call-me-now", "applicantPhone is invalid");
        assertInvalid("966+501234567", "applicantPhone is invalid");
        assertInvalid("++966501234567", "applicantPhone is invalid");
        assertInvalid("+966\u0000501234567", "applicantPhone is invalid");
        assertInvalid("<script>966501234567</script>", "applicantPhone is invalid");
    }

    @Test
    void mapsApplicantPhoneAsRequiredImmutablePii() throws Exception {
        Column column = JobApplication.class.getDeclaredField("applicantPhone")
                .getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("applicant_phone");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(50);
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setApplicantPhone", "changeApplicantPhone");
    }

    @Test
    void databaseRequiresNonblankPhoneWithSafeCharacters() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("applicant_phone VARCHAR(50) NOT NULL")
                .contains("ck_job_applications_phone_not_blank")
                .contains("ck_job_applications_phone_format")
                .contains("[+0-9٠-٩۰-۹() .-]");
    }

    private static void assertInvalid(String phone, String message) {
        assertThatThrownBy(() -> application(phone))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobApplication application(String phone) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", phone, null, null,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
