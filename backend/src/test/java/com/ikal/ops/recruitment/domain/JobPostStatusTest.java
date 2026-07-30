package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobPostStatusTest {

    @Test
    void definesStablePublicationStatusesAndStartsInDraft() {
        assertThat(JobPostStatus.values()).containsExactly(
                JobPostStatus.DRAFT,
                JobPostStatus.PUBLISHED,
                JobPostStatus.CLOSED);
        assertThat(JobPostStatus.valueOf("PUBLISHED")).isEqualTo(JobPostStatus.PUBLISHED);

        JobPost post = post();
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.DRAFT);
        assertThat(post.getPublishedAt()).isNull();
        assertThat(post.getClosedAt()).isNull();
    }

    @Test
    void followsDraftPublishedClosedLifecycleWithMatchingTimestamps() {
        JobPost post = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        Instant closedAt = Instant.parse("2026-08-14T10:00:00Z");

        post.publish(publishedAt);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);
        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);
        assertThat(post.getClosedAt()).isNull();

        post.close(closedAt);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.CLOSED);
        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);
        assertThat(post.getClosedAt()).isEqualTo(closedAt);
    }

    @Test
    void rejectsSkippedRepeatedAndBackwardTransitionsWithoutChangingState() {
        JobPost draft = post();
        assertThatThrownBy(() -> draft.close(Instant.now()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("job post must be PUBLISHED to close");
        assertThat(draft.getStatus()).isEqualTo(JobPostStatus.DRAFT);

        JobPost published = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        published.publish(publishedAt);
        assertThatThrownBy(() -> published.publish(publishedAt.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("job post must be DRAFT to publish");
        assertThat(published.getPublishedAt()).isEqualTo(publishedAt);

        JobPost closed = post();
        closed.publish(publishedAt);
        closed.close(publishedAt.plusSeconds(60));
        assertThatThrownBy(() -> closed.close(publishedAt.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> closed.publish(publishedAt.plusSeconds(120)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(closed.getStatus()).isEqualTo(JobPostStatus.CLOSED);
    }

    @Test
    void rejectsClosureBeforePublicationWithoutPartialMutation() {
        JobPost post = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        post.publish(publishedAt);

        assertThatThrownBy(() -> post.close(publishedAt.minusNanos(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("closedAt cannot be before publishedAt");
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);
        assertThat(post.getClosedAt()).isNull();
    }

    @Test
    void persistsStatusByStableEnumNameAndDatabaseEnforcesLifecycle() throws Exception {
        var field = JobPost.class.getDeclaredField("status");
        Enumerated enumerated = field.getAnnotation(Enumerated.class);
        Column column = field.getAnnotation(Column.class);
        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
        assertThat(column.name()).isEqualTo("status");
        assertThat(column.nullable()).isFalse();
        assertThat(JobPost.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setStatus", "changeStatus");

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("status VARCHAR(30) NOT NULL DEFAULT 'DRAFT'")
                .contains("status IN ('DRAFT','PUBLISHED','CLOSED')")
                .contains("ck_job_posts_lifecycle")
                .contains("status = 'PUBLISHED' AND published_at IS NOT NULL")
                .contains("status = 'CLOSED' AND published_at IS NOT NULL AND closed_at IS NOT NULL");
    }

    private static JobPost post() {
        return new JobPost(UUID.randomUUID(), "Role", "وظيفة", "Description", "وصف",
                "Requirements", "متطلبات", JobType.FULL_TIME);
    }
}
