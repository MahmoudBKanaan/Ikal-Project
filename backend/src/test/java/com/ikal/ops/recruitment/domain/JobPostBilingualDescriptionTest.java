package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostBilingualDescriptionTest {

    @Test
    void trimsAndPreservesIndependentEnglishAndArabicDescriptions() {
        JobPost post = post(" Lead multi-brand restaurant operations. ",
                " قُدْ عمليات المطاعم متعدّدة العلامات. ");

        assertThat(post.getDescriptionEn()).isEqualTo("Lead multi-brand restaurant operations.");
        assertThat(post.getDescriptionAr()).isEqualTo("قُدْ عمليات المطاعم متعدّدة العلامات.");
        assertThat(post.getDescriptionEn()).isNotEqualTo(post.getDescriptionAr());
        assertThat(post.getNormalizedSearchText())
                .contains("lead multi-brand restaurant operations", "قد عمليات المطاعم");
    }

    @Test
    void requiresBothDescriptionsAndRejectsUpdatesAtomically() {
        assertInvalid(null, "وصف", "descriptionEn is required");
        assertInvalid(" ", "وصف", "descriptionEn is required");
        assertInvalid("Description", null, "descriptionAr is required");
        assertInvalid("Description", " ", "descriptionAr is required");

        JobPost existing = post("Original description", "الوصف الأصلي");
        assertThatThrownBy(() -> existing.updateContent("Changed title", "عنوان معدّل",
                "Changed description", " ", "Requirements", "متطلبات", JobType.CONTRACT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("descriptionAr is required");
        assertThat(existing.getTitleEn()).isEqualTo("Role title");
        assertThat(existing.getDescriptionEn()).isEqualTo("Original description");
        assertThat(existing.getDescriptionAr()).isEqualTo("الوصف الأصلي");
        assertThat(existing.getJobType()).isEqualTo(JobType.FULL_TIME);
    }

    @Test
    void enforcesUnicodeCodePointLimitAndRejectsUnsafeDescriptions() {
        JobPost maximum = post("😀".repeat(10000), "ع".repeat(10000));
        assertThat(maximum.getDescriptionEn().codePointCount(
                0, maximum.getDescriptionEn().length())).isEqualTo(10000);
        assertThat(maximum.getDescriptionAr()).hasSize(10000);

        assertInvalid("😀".repeat(10001), "وصف", "descriptionEn is invalid");
        assertInvalid("Description", "ع".repeat(10001), "descriptionAr is invalid");
        assertInvalid("Bad\u0000description", "وصف", "descriptionEn is invalid");
        assertInvalid("<script>alert(1)</script>", "وصف", "descriptionEn is invalid");
        assertInvalid("Description", "<img src=x onerror=alert(1)>",
                "descriptionAr is invalid");
    }

    @Test
    void mapsAndConstrainsBothRequiredTextColumns() throws Exception {
        assertDescriptionColumn("descriptionEn", "description_en");
        assertDescriptionColumn("descriptionAr", "description_ar");

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("description_en TEXT NOT NULL")
                .contains("description_ar TEXT NOT NULL")
                .contains("ck_job_posts_description_en_not_blank")
                .contains("ck_job_posts_description_ar_not_blank");
    }

    private static void assertDescriptionColumn(String field, String columnName) throws Exception {
        Column column = JobPost.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.columnDefinition()).isEqualTo("TEXT");
    }

    private static void assertInvalid(String descriptionEn, String descriptionAr, String message) {
        assertThatThrownBy(() -> post(descriptionEn, descriptionAr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobPost post(String descriptionEn, String descriptionAr) {
        return new JobPost(UUID.randomUUID(), "Role title", "المسمى الوظيفي",
                descriptionEn, descriptionAr, "Relevant experience", "خبرة ذات صلة",
                JobType.FULL_TIME);
    }
}
