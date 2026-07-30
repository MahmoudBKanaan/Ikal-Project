package com.ikal.ops.recruitment.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class JobTypeTest {

    @Test
    void definesStableSupportedEmploymentTypes() {
        assertThat(JobType.values()).containsExactly(
                JobType.FULL_TIME,
                JobType.PART_TIME,
                JobType.CONTRACT,
                JobType.INTERNSHIP,
                JobType.TEMPORARY);
        assertThat(JobType.valueOf("FULL_TIME")).isEqualTo(JobType.FULL_TIME);
    }

    @Test
    void requiresJobTypeOnCreationAndUpdatesItAtomically() {
        assertThatThrownBy(() -> post(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jobType is required");

        JobPost post = post(JobType.FULL_TIME);
        post.updateContent("Role", "وظيفة", "Description", "وصف",
                "Requirements", "متطلبات", JobType.CONTRACT);
        assertThat(post.getJobType()).isEqualTo(JobType.CONTRACT);

        assertThatThrownBy(() -> post.updateContent("Changed", "معدّل",
                "Changed description", "وصف معدّل", "Changed requirements", "متطلبات معدّلة",
                null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jobType is required");
        assertThat(post.getTitleEn()).isEqualTo("Role");
        assertThat(post.getJobType()).isEqualTo(JobType.CONTRACT);
    }

    @Test
    void persistsJobTypeByStableEnumNameInRequiredColumn() throws Exception {
        var field = JobPost.class.getDeclaredField("jobType");
        Enumerated enumerated = field.getAnnotation(Enumerated.class);
        Column column = field.getAnnotation(Column.class);

        assertThat(enumerated.value()).isEqualTo(EnumType.STRING);
        assertThat(column.name()).isEqualTo("job_type");
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(30);
        assertThat(JobPost.class.getMethods())
                .extracting(java.lang.reflect.Method::getName)
                .doesNotContain("setJobType");
    }

    @Test
    void databaseConstraintMatchesSupportedJobTypes() throws Exception {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V127__create_job_posts.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("job_type VARCHAR(30) NOT NULL")
                .contains("ck_job_posts_job_type")
                .contains("'FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','TEMPORARY'");
    }

    private static JobPost post(JobType jobType) {
        return new JobPost(UUID.randomUUID(), "Role", "وظيفة", "Description", "وصف",
                "Requirements", "متطلبات", jobType);
    }
}
