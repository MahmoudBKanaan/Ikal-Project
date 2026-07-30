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
class JobApplicationCoverLetterTest {

    @Test
    void treatsMissingOrBlankCoverLetterAsAbsent() {
        assertThat(application(null).getCoverLetter()).isNull();
        assertThat(application("").getCoverLetter()).isNull();
        assertThat(application("   ").getCoverLetter()).isNull();
    }

    @Test
    void preservesArabicMixedScriptAndPunctuationExactly() {
        String coverLetter = " لديّ خبرة ٥ سنوات في Operations وإدارة الفِرَق — شكرًا لكم. ";

        assertThat(application(coverLetter).getCoverLetter()).isEqualTo(coverLetter);
    }

    @Test
    void enforcesUnicodeCodePointLimit() {
        JobApplication maximum = application("😀".repeat(5000));
        assertThat(maximum.getCoverLetter().codePointCount(
                0, maximum.getCoverLetter().length())).isEqualTo(5000);

        assertInvalid("😀".repeat(5001), "coverLetter is invalid");
        assertInvalid("ع".repeat(5001), "coverLetter is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousHtml() {
        assertInvalid("Letter\u0000content", "coverLetter is invalid");
        assertInvalid("<script>alert(1)</script>", "coverLetter is invalid");
        assertInvalid("<img src=x onerror=alert(1)>", "coverLetter is invalid");
    }

    @Test
    void mapsCoverLetterAsOptionalImmutableText() throws Exception {
        Column column = JobApplication.class.getDeclaredField("coverLetter")
                .getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("cover_letter");
        assertThat(column.nullable()).isTrue();
        assertThat(column.updatable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("TEXT");
        assertThat(JobApplication.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setCoverLetter", "changeCoverLetter");
    }

    @Test
    void databaseKeepsCoverLetterOptionalButRejectsStoredBlankValue() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V128__create_job_applications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("cover_letter TEXT")
                .doesNotContain("cover_letter TEXT NOT NULL")
                .contains("ck_job_applications_cover_letter_not_blank")
                .contains("cover_letter IS NULL OR btrim(cover_letter) <> ''");
    }

    private static void assertInvalid(String coverLetter, String message) {
        assertThatThrownBy(() -> application(coverLetter))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobApplication application(String coverLetter) {
        return new JobApplication(UUID.randomUUID(), UUID.randomUUID(), "Applicant",
                "applicant@example.com", "+966500000000", null, coverLetter,
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
