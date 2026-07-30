package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostBilingualRequirementsTest {

    @Test
    void trimsAndPreservesIndependentEnglishAndArabicRequirements() {
        JobPost post = post(" Five years of restaurant operations experience. ",
                " خِبرة خمس سنوات في عمليات المطاعم. ");

        assertThat(post.getRequirementsEn())
                .isEqualTo("Five years of restaurant operations experience.");
        assertThat(post.getRequirementsAr())
                .isEqualTo("خِبرة خمس سنوات في عمليات المطاعم.");
        assertThat(post.getRequirementsEn()).isNotEqualTo(post.getRequirementsAr());
        assertThat(post.getNormalizedSearchText())
                .contains("five years of restaurant operations experience",
                        "خبره خمس سنوات في عمليات المطاعم");
    }

    @Test
    void requiresBothLocalizedRequirementsAndRejectsUpdatesAtomically() {
        assertInvalid(null, "متطلبات", "requirementsEn is required");
        assertInvalid(" ", "متطلبات", "requirementsEn is required");
        assertInvalid("Requirements", null, "requirementsAr is required");
        assertInvalid("Requirements", " ", "requirementsAr is required");

        JobPost existing = post("Original requirements", "المتطلبات الأصلية");
        assertThatThrownBy(() -> existing.updateContent("Changed title", "عنوان معدّل",
                "Changed description", "وصف معدّل", "Changed requirements", " ",
                JobType.CONTRACT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("requirementsAr is required");
        assertThat(existing.getTitleEn()).isEqualTo("Role title");
        assertThat(existing.getDescriptionEn()).isEqualTo("Role description");
        assertThat(existing.getRequirementsEn()).isEqualTo("Original requirements");
        assertThat(existing.getRequirementsAr()).isEqualTo("المتطلبات الأصلية");
        assertThat(existing.getJobType()).isEqualTo(JobType.FULL_TIME);
    }

    @Test
    void enforcesUnicodeCodePointLimitAndRejectsUnsafeRequirements() {
        JobPost maximum = post("😀".repeat(10000), "ع".repeat(10000));
        assertThat(maximum.getRequirementsEn().codePointCount(
                0, maximum.getRequirementsEn().length())).isEqualTo(10000);
        assertThat(maximum.getRequirementsAr()).hasSize(10000);

        assertInvalid("😀".repeat(10001), "متطلبات", "requirementsEn is invalid");
        assertInvalid("Requirements", "ع".repeat(10001), "requirementsAr is invalid");
        assertInvalid("Bad\u0000requirements", "متطلبات", "requirementsEn is invalid");
        assertInvalid("<script>alert(1)</script>", "متطلبات", "requirementsEn is invalid");
        assertInvalid("Requirements", "<img src=x onerror=alert(1)>",
                "requirementsAr is invalid");
    }

    @Test
    void mapsAndConstrainsBothRequiredTextColumns() throws Exception {
        assertRequirementsColumn("requirementsEn", "requirements_en");
        assertRequirementsColumn("requirementsAr", "requirements_ar");

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("requirements_en TEXT NOT NULL")
                .contains("requirements_ar TEXT NOT NULL")
                .contains("ck_job_posts_requirements_en_not_blank")
                .contains("ck_job_posts_requirements_ar_not_blank");
    }

    private static void assertRequirementsColumn(String field, String columnName) throws Exception {
        Column column = JobPost.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("TEXT");
    }

    private static void assertInvalid(String requirementsEn, String requirementsAr, String message) {
        assertThatThrownBy(() -> post(requirementsEn, requirementsAr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobPost post(String requirementsEn, String requirementsAr) {
        return new JobPost(UUID.randomUUID(), "Role title", "المسمى الوظيفي",
                "Role description", "الوصف الوظيفي", requirementsEn, requirementsAr,
                JobType.FULL_TIME);
    }
}
