package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostBilingualTitleTest {

    @Test
    void trimsAndPreservesIndependentEnglishAndArabicTitles() {
        JobPost post = post(" Senior Operations Manager ", " مُدير العمليات الأوّل ");

        assertThat(post.getTitleEn()).isEqualTo("Senior Operations Manager");
        assertThat(post.getTitleAr()).isEqualTo("مُدير العمليات الأوّل");
        assertThat(post.getTitleEn()).isNotEqualTo(post.getTitleAr());
        assertThat(post.getNormalizedSearchText())
                .contains("senior operations manager", "مدير العمليات الاول");
    }

    @Test
    void requiresBothLocalizedTitlesAndUpdatesThemAtomically() {
        assertInvalid(null, "عنوان", "titleEn is required");
        assertInvalid(" ", "عنوان", "titleEn is required");
        assertInvalid("Title", null, "titleAr is required");
        assertInvalid("Title", " ", "titleAr is required");

        JobPost existing = post("Original", "الأصلي");
        assertThatThrownBy(() -> existing.updateContent("Changed", " ",
                "Description", "وصف", "Requirements", "متطلبات", JobType.FULL_TIME))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleAr is required");
        assertThat(existing.getTitleEn()).isEqualTo("Original");
        assertThat(existing.getTitleAr()).isEqualTo("الأصلي");
    }

    @Test
    void enforcesUnicodeCodePointLengthAndRejectsUnsafeTitles() {
        JobPost maximum = post("😀".repeat(255), "ع".repeat(255));
        assertThat(maximum.getTitleEn().codePointCount(0, maximum.getTitleEn().length()))
                .isEqualTo(255);
        assertThat(maximum.getTitleAr()).hasSize(255);

        assertInvalid("😀".repeat(256), "عنوان", "titleEn is invalid");
        assertInvalid("Title", "ع".repeat(256), "titleAr is invalid");
        assertInvalid("Bad\u0000Title", "عنوان", "titleEn is invalid");
        assertInvalid("<script>alert(1)</script>", "عنوان", "titleEn is invalid");
        assertInvalid("Title", "<img src=x onerror=alert(1)>", "titleAr is invalid");
    }

    @Test
    void mapsAndConstrainsBothRequiredTitleColumns() throws Exception {
        assertTitleColumn("titleEn", "title_en");
        assertTitleColumn("titleAr", "title_ar");

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("ck_job_posts_title_en_not_blank")
                .contains("ck_job_posts_title_ar_not_blank");
    }

    private static void assertTitleColumn(String field, String columnName) throws Exception {
        Column column = JobPost.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
    }

    private static void assertInvalid(String titleEn, String titleAr, String message) {
        assertThatThrownBy(() -> post(titleEn, titleAr))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static JobPost post(String titleEn, String titleAr) {
        return new JobPost(UUID.randomUUID(), titleEn, titleAr,
                "Manage restaurant operations", "إدارة عمليات المطاعم",
                "Relevant experience", "خبرة ذات صلة", JobType.FULL_TIME);
    }
}
