package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostTest {

    @Test
    void createsCompanyScopedBilingualSearchableDraft() {
        UUID companyId = UUID.randomUUID();
        JobPost post = new JobPost(companyId, " Operations Manager ", " مُدير العمليات ",
                " Lead restaurant operations ", " قيادة عمليات المطاعم ",
                " Five years experience ", " خبرة خمس سنوات ", JobType.FULL_TIME);

        assertThat(post.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(post.getTitleEn()).isEqualTo("Operations Manager");
        assertThat(post.getTitleAr()).isEqualTo("مُدير العمليات");
        assertThat(post.getDescriptionAr()).isEqualTo("قيادة عمليات المطاعم");
        assertThat(post.getRequirementsAr()).isEqualTo("خبرة خمس سنوات");
        assertThat(post.getNormalizedSearchText())
                .contains("مدير العمليات", "operations manager", "قياده عمليات المطاعم");
        assertThat(post.getJobType()).isEqualTo(JobType.FULL_TIME);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.DRAFT);
        assertThat(post.getPublishedAt()).isNull();
        assertThat(post.getClosedAt()).isNull();
    }

    @Test
    void publishesAndClosesWithConsistentLifecycleTimestamps() {
        JobPost post = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        Instant closedAt = Instant.parse("2026-08-14T10:00:00Z");

        post.publish(publishedAt);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);
        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);

        post.close(closedAt);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.CLOSED);
        assertThat(post.getClosedAt()).isEqualTo(closedAt);
    }

    @Test
    void rejectsInvalidLifecycleAndUnsafeOrIncompleteContent() {
        JobPost draft = post();
        assertThatThrownBy(() -> draft.close(Instant.now()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> draft.publish(null))
                .isInstanceOf(NullPointerException.class);

        JobPost published = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        published.publish(publishedAt);
        assertThatThrownBy(() -> published.close(publishedAt.minusSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(published.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);

        assertThatThrownBy(() -> new JobPost(UUID.randomUUID(), " ", "عنوان",
                "Description", "وصف", "Requirements", "متطلبات", JobType.CONTRACT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("titleEn is required");
        assertThatThrownBy(() -> new JobPost(UUID.randomUUID(), "Title", "عنوان",
                "<script>alert(1)</script>", "وصف", "Requirements", "متطلبات",
                JobType.CONTRACT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("descriptionEn is invalid");
    }

    @Test
    void mapsStableEnumsAndRequiredBilingualColumns() throws Exception {
        assertThat(JobPost.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(IkalScopedEntity.class).isAssignableFrom(JobPost.class);
        assertEnumColumn("jobType", "job_type");
        assertEnumColumn("status", "status");
        assertRequiredColumn("titleEn", "title_en");
        assertRequiredColumn("titleAr", "title_ar");
        assertRequiredColumn("descriptionEn", "description_en");
        assertRequiredColumn("descriptionAr", "description_ar");
        assertRequiredColumn("requirementsEn", "requirements_en");
        assertRequiredColumn("requirementsAr", "requirements_ar");
        assertRequiredColumn("normalizedSearchText", "normalized_search_text");
    }

    private static void assertEnumColumn(String field, String name) throws Exception {
        var declared = JobPost.class.getDeclaredField(field);
        assertThat(declared.getAnnotation(Column.class).name()).isEqualTo(name);
        assertThat(declared.getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static void assertRequiredColumn(String field, String name) throws Exception {
        Column column = JobPost.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isFalse();
    }

    private static JobPost post() {
        return new JobPost(UUID.randomUUID(), "Chef", "طاهٍ", "Prepare food", "إعداد الطعام",
                "Kitchen experience", "خبرة في المطبخ", JobType.FULL_TIME);
    }
}
