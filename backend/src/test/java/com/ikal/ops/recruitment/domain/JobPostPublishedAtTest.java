package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.recruitment.repository.JobPostRepository;
import jakarta.persistence.Column;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostPublishedAtTest {

    @Test
    void remainsNullForDraftAndIsSetAtomicallyWhenPublished() {
        JobPost post = post();
        assertThat(post.getPublishedAt()).isNull();
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.DRAFT);

        Instant publishedAt = Instant.parse("2026-07-14T10:15:30.123456Z");
        post.publish(publishedAt);

        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);
        assertThat(post.getClosedAt()).isNull();
    }

    @Test
    void rejectsMissingPublicationTimeWithoutChangingDraft() {
        JobPost post = post();

        assertThatThrownBy(() -> post.publish(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("publishedAt is required");
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.DRAFT);
        assertThat(post.getPublishedAt()).isNull();
    }

    @Test
    void preservesOriginalPublicationTimeAfterClosureAndRejectsReplacement() {
        JobPost post = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        post.publish(publishedAt);

        assertThatThrownBy(() -> post.publish(publishedAt.plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);

        post.close(publishedAt.plusSeconds(3600));
        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);
    }

    @Test
    void mapsTimestampAndUsesItForPublishedPublicOrdering() throws Exception {
        Column column = JobPost.class.getDeclaredField("publishedAt").getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo("published_at");
        assertThat(column.nullable()).isTrue();
        assertThat(JobPost.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setPublishedAt");
        assertThat(JobPostRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc", JobPostStatus.class))
                .isNotNull();
    }

    @Test
    void databaseRequiresPublicationTimeOnlyForPublishedOrClosedPosts() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("published_at TIMESTAMPTZ")
                .contains("status = 'DRAFT' AND published_at IS NULL")
                .contains("status = 'PUBLISHED' AND published_at IS NOT NULL")
                .contains("status = 'CLOSED' AND published_at IS NOT NULL")
                .contains("ON job_posts (published_at DESC, id)");
    }

    private static JobPost post() {
        return new JobPost(UUID.randomUUID(), "Role", "وظيفة", "Description", "وصف",
                "Requirements", "متطلبات", JobType.FULL_TIME);
    }
}
