package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Anonymous, read-only query boundary for published recruitment opportunities. */
@Service
public class PublicJobQueryService {
    private final JobPostRepository jobPosts;

    public PublicJobQueryService(JobPostRepository jobPosts) {
        this.jobPosts = Objects.requireNonNull(jobPosts, "jobPosts is required");
    }

    @Transactional(readOnly = true)
    public List<PublicJobResponse> listPublished(String locale) {
        return jobPosts.findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        JobPostStatus.PUBLISHED)
                .stream()
                .filter(PublicJobQueryService::isPublished)
                .map(job -> toResponse(job, locale))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PublicJobResponse> searchPublished(String query, String locale) {
        String searchQuery = query == null || query.isBlank() ? null : query.trim();
        return jobPosts.searchPublished(searchQuery).stream()
                .filter(PublicJobQueryService::isPublished)
                .map(job -> toResponse(job, locale))
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicJobResponse getPublished(UUID id, String locale) {
        Objects.requireNonNull(id, "job id is required");
        JobPost job = jobPosts.findByIdAndStatusAndDeletedAtIsNull(
                        id, JobPostStatus.PUBLISHED)
                .filter(PublicJobQueryService::isPublished)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
        return toResponse(job, locale);
    }

    private static PublicJobResponse toResponse(JobPost job, String locale) {
        return new PublicJobResponse(
                job.getId(),
                LocalizedDisplayFieldResolver.displayTitle(
                        job.getTitleAr(), job.getTitleEn(), locale),
                LocalizedDisplayFieldResolver.displayDescription(
                        job.getDescriptionAr(), job.getDescriptionEn(), locale),
                LocalizedDisplayFieldResolver.resolve(
                        job.getRequirementsAr(), job.getRequirementsEn(), locale),
                job.getJobType(),
                job.getPublishedAt());
    }

    private static boolean isPublished(JobPost job) {
        return job != null
                && job.getStatus() == JobPostStatus.PUBLISHED
                && job.getPublishedAt() != null
                && !job.isDeleted();
    }
}
