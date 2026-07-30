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
class JobPostClosedAtTest {

    @Test
    void remainsNullUntilPublishedPostIsClosed() {
        JobPost post = post();
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        Instant closedAt = Instant.parse("2026-08-14T10:15:30.123456Z");

        assertThat(post.getClosedAt()).isNull();
        post.publish(publishedAt);
        assertThat(post.getClosedAt()).isNull();

        post.close(closedAt);
        assertThat(post.getClosedAt()).isEqualTo(closedAt);
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.CLOSED);
        assertThat(post.getPublishedAt()).isEqualTo(publishedAt);
    }

    @Test
    void rejectsMissingClosureTimeWithoutChangingPublishedPost() {
        JobPost post = publishedPost();

        assertThatThrownBy(() -> post.close(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("closedAt is required");
        assertThat(post.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);
        assertThat(post.getClosedAt()).isNull();
    }

    @Test
    void rejectsClosureBeforePublicationAndAllowsSameInstant() {
        Instant publishedAt = Instant.parse("2026-07-14T10:00:00Z");
        JobPost invalid = post();
        invalid.publish(publishedAt);
        assertThatThrownBy(() -> invalid.close(publishedAt.minusNanos(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("closedAt cannot be before publishedAt");
        assertThat(invalid.getClosedAt()).isNull();
        assertThat(invalid.getStatus()).isEqualTo(JobPostStatus.PUBLISHED);

        JobPost immediate = post();
        immediate.publish(publishedAt);
        immediate.close(publishedAt);
        assertThat(immediate.getClosedAt()).isEqualTo(publishedAt);
        assertThat(immediate.getStatus()).isEqualTo(JobPostStatus.CLOSED);
    }

    @Test
    void closureTimeCannotBeReplacedAfterTerminalClosure() {
        JobPost post = publishedPost();
        Instant closedAt = post.getPublishedAt().plusSeconds(3600);
        post.close(closedAt);

        assertThatThrownBy(() -> post.close(closedAt.plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("job post must be PUBLISHED to close");
        assertThat(post.getClosedAt()).isEqualTo(closedAt);
        assertThat(JobPost.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setClosedAt");
    }

    @Test
    void mapsNullableTimestampAndDatabaseEnforcesClosureChronology() throws Exception {
        Column column = JobPost.class.getDeclaredField("closedAt").getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo("closed_at");
        assertThat(column.nullable()).isTrue();

        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertThat(migration)
                .contains("closed_at TIMESTAMPTZ")
                .contains("status = 'DRAFT' AND published_at IS NULL AND closed_at IS NULL")
                .contains("status = 'PUBLISHED' AND published_at IS NOT NULL AND closed_at IS NULL")
                .contains("status = 'CLOSED' AND published_at IS NOT NULL AND closed_at IS NOT NULL")
                .contains("closed_at >= published_at");
    }

    private static JobPost publishedPost() {
        JobPost post = post();
        post.publish(Instant.parse("2026-07-14T10:00:00Z"));
        return post;
    }

    private static JobPost post() {
        return new JobPost(UUID.randomUUID(), "Role", "وظيفة", "Description", "وصف",
                "Requirements", "متطلبات", JobType.FULL_TIME);
    }
}
