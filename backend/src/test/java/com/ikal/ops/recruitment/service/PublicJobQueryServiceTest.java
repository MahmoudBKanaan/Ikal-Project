package com.ikal.ops.recruitment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobType;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicJobQueryServiceTest {
    @Mock private JobPostRepository jobPosts;
    @InjectMocks private PublicJobQueryService service;

    @Test
    void listsOnlyPublishedJobsInRepositoryPublicationOrder() throws Exception {
        JobPost newest = publishedJob("Operations Lead", "قائد العمليات",
                Instant.parse("2026-07-14T12:00:00Z"));
        JobPost older = publishedJob("Barista", "باريستا",
                Instant.parse("2026-07-13T12:00:00Z"));
        when(jobPosts.findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                JobPostStatus.PUBLISHED)).thenReturn(List.of(newest, older));

        List<PublicJobResponse> result = service.listPublished("en-SA");

        assertThat(result).extracting(PublicJobResponse::title)
                .containsExactly("Operations Lead", "Barista");
        assertThat(result).allSatisfy(job -> {
            assertThat(job.description()).isEqualTo("English description");
            assertThat(job.requirements()).isEqualTo("English requirements");
            assertThat(job.jobType()).isEqualTo(JobType.FULL_TIME);
        });
        verify(jobPosts).findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                JobPostStatus.PUBLISHED);
    }

    @Test
    void localizesEveryPublicDisplayFieldToArabic() throws Exception {
        when(jobPosts.findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                JobPostStatus.PUBLISHED)).thenReturn(List.of(publishedJob(
                        "Barista", "باريستا", Instant.parse("2026-07-14T12:00:00Z"))));

        PublicJobResponse result = service.listPublished("ar-SA").getFirst();

        assertThat(result.title()).isEqualTo("باريستا");
        assertThat(result.description()).isEqualTo("الوصف العربي");
        assertThat(result.requirements()).isEqualTo("المتطلبات العربية");
    }

    @Test
    void searchesPublishedJobsWithTrimmedArabicQueryAndLocalizedResults() throws Exception {
        JobPost job = publishedJob("Operations Manager", "مُدير الـعَمَليات",
                Instant.parse("2026-07-14T12:00:00Z"));
        when(jobPosts.searchPublished("مدير العمليات")).thenReturn(List.of(job));

        List<PublicJobResponse> result =
                service.searchPublished("  مدير العمليات  ", "ar-SA");

        assertThat(result).extracting(PublicJobResponse::title)
                .containsExactly("مُدير الـعَمَليات");
        verify(jobPosts).searchPublished("مدير العمليات");
    }

    @Test
    void returnsImmutableEmptyListWhenThereAreNoPublishedJobs() {
        when(jobPosts.findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                JobPostStatus.PUBLISHED)).thenReturn(List.of());

        List<PublicJobResponse> result = service.listPublished("en");

        assertThat(result).isEmpty();
        assertThatThrownBy(() -> result.add(null))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void publicProjectionDoesNotExposeBilingualTenantOrManagementFields() {
        assertThat(PublicJobResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly("id", "title", "description", "requirements",
                        "jobType", "publishedAt", "applicationsOpenAt",
                        "applicationsCloseAt", "questions")
                .doesNotContain("ikalCompanyId", "status", "titleEn", "titleAr",
                        "descriptionEn", "descriptionAr", "requirementsEn", "requirementsAr");
    }

    @Test
    void returnsLocalizedPublishedJobDetails() throws Exception {
        UUID id = UUID.randomUUID();
        JobPost job = publishedJob("Barista", "باريستا",
                Instant.parse("2026-07-14T12:00:00Z"));
        setId(job, id);
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(job));

        PublicJobResponse result = service.getPublished(id, "ar-SA");

        assertThat(result.id()).isEqualTo(id);
        assertThat(result.title()).isEqualTo("باريستا");
        assertThat(result.description()).isEqualTo("الوصف العربي");
        assertThat(result.requirements()).isEqualTo("المتطلبات العربية");
        assertThat(result.jobType()).isEqualTo(JobType.FULL_TIME);
        assertThat(result.publishedAt()).isEqualTo(Instant.parse("2026-07-14T12:00:00Z"));
        verify(jobPosts).findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED);
    }

    @Test
    void missingUnpublishedClosedOrDeletedJobUsesSameNonEnumeratingOutcome() {
        UUID id = UUID.randomUUID();
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPublished(id, "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("job.not_found_or_access_denied");
        verify(jobPosts).findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED);
    }

    @Test
    void failsClosedIfRepositoryUnexpectedlyReturnsDraftJob() {
        UUID id = UUID.randomUUID();
        JobPost draft = new JobPost(UUID.randomUUID(), "Private job", "وظيفة خاصة",
                "Draft description", "مسودة", "Requirements", "المتطلبات",
                JobType.FULL_TIME);
        when(jobPosts.findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                JobPostStatus.PUBLISHED)).thenReturn(List.of(draft));
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(draft));

        assertThat(service.listPublished("en")).isEmpty();
        assertThatThrownBy(() -> service.getPublished(id, "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("job.not_found_or_access_denied");
    }

    @Test
    void failsClosedIfRepositoryUnexpectedlyReturnsClosedJob() throws Exception {
        UUID id = UUID.randomUUID();
        Instant publishedAt = Instant.parse("2026-07-14T12:00:00Z");
        JobPost closed = publishedJob("Closed role", "\u0648\u0638\u064a\u0641\u0629 \u0645\u063a\u0644\u0642\u0629", publishedAt);
        closed.close(publishedAt.plusSeconds(3600));
        when(jobPosts.findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                JobPostStatus.PUBLISHED)).thenReturn(List.of(closed));
        when(jobPosts.findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED))
                .thenReturn(Optional.of(closed));

        assertThat(service.listPublished("en")).isEmpty();
        assertThatThrownBy(() -> service.getPublished(id, "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("job.not_found_or_access_denied");
    }

    private static JobPost publishedJob(String titleEn, String titleAr, Instant publishedAt)
            throws Exception {
        JobPost job = new JobPost(UUID.randomUUID(), titleEn, titleAr,
                "English description", "الوصف العربي",
                "English requirements", "المتطلبات العربية", JobType.FULL_TIME);
        setId(job, UUID.randomUUID());
        job.publish(publishedAt);
        return job;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
