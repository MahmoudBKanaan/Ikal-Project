package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobQuestion;
import com.ikal.ops.recruitment.dto.PublicJobQuestionResponse;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.recruitment.repository.JobQuestionRepository;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Anonymous, read-only query boundary for published recruitment opportunities. */
@Service
public class PublicJobQueryService {
  private final JobPostRepository jobPosts;
  private final JobQuestionRepository questions;
  private final Clock clock;

  public PublicJobQueryService(JobPostRepository jobPosts) {
    this(jobPosts, null, Clock.systemUTC());
  }

  @org.springframework.beans.factory.annotation.Autowired
  public PublicJobQueryService(
      JobPostRepository jobPosts, JobQuestionRepository questions, Clock clock) {
    this.jobPosts = Objects.requireNonNull(jobPosts, "jobPosts is required");
    this.questions = questions;
    this.clock = clock == null ? Clock.systemUTC() : clock;
  }

  @Transactional(readOnly = true)
  public List<PublicJobResponse> listPublished(String locale) {
    return jobPosts
        .findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(JobPostStatus.PUBLISHED)
        .stream()
        .filter(job -> isPublished(job, clock))
        .map(job -> toResponse(job, questionList(job), locale))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<PublicJobResponse> searchPublished(String query, String locale) {
    String searchQuery = query == null || query.isBlank() ? null : query.trim();
    return jobPosts.searchPublished(searchQuery).stream()
        .filter(job -> isPublished(job, clock))
        .map(job -> toResponse(job, questionList(job), locale))
        .toList();
  }

  @Transactional(readOnly = true)
  public PublicJobResponse getPublished(UUID id, String locale) {
    Objects.requireNonNull(id, "job id is required");
    JobPost job =
        jobPosts
            .findByIdAndStatusAndDeletedAtIsNull(id, JobPostStatus.PUBLISHED)
            .filter(candidate -> isPublished(candidate, clock))
            .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
    return toResponse(job, questionList(job), locale);
  }

  static PublicJobResponse toResponse(JobPost job, List<JobQuestion> questions, String locale) {
    return new PublicJobResponse(
        job.getId(),
        LocalizedDisplayFieldResolver.displayTitle(job.getTitleAr(), job.getTitleEn(), locale),
        LocalizedDisplayFieldResolver.displayDescription(
            job.getDescriptionAr(), job.getDescriptionEn(), locale),
        LocalizedDisplayFieldResolver.resolve(
            job.getRequirementsAr(), job.getRequirementsEn(), locale),
        job.getJobType(),
        job.getPublishedAt(),
        job.getApplicationsOpenAt(),
        job.getApplicationsCloseAt(),
        questions.stream()
            .map(
                question ->
                    new PublicJobQuestionResponse(
                        question.getId(),
                        LocalizedDisplayFieldResolver.resolve(
                            question.getPromptAr(), question.getPromptEn(), locale),
                        question.getResponseType(),
                        question.isRequired(),
                        question.getOptions(),
                        question.getSortOrder()))
            .toList());
  }

  private static boolean isPublished(JobPost job, Clock clock) {
    return job != null && job.isPubliclyOpen(clock.instant());
  }

  private List<JobQuestion> questionList(JobPost job) {
    return questions == null
        ? List.of()
        : questions.findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
            job.getId(), job.getIkalCompanyId());
  }
}
