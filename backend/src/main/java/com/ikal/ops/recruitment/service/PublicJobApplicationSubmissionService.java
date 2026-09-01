package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationAnswer;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import com.ikal.ops.recruitment.domain.JobQuestion;
import com.ikal.ops.recruitment.domain.JobQuestionResponseType;
import com.ikal.ops.recruitment.dto.PublicJobApplicationAnswerRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationSubmissionResponse;
import com.ikal.ops.recruitment.event.JobApplicationSubmittedEvent;
import com.ikal.ops.recruitment.repository.JobApplicationAnswerRepository;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.recruitment.repository.JobQuestionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Transactional public submission boundary for SKB recruitment applications. */
@Service
public class PublicJobApplicationSubmissionService {
  private final JobPostRepository jobPosts;
  private final JobApplicationRepository applications;
  private final JobQuestionRepository questions;
  private final JobApplicationAnswerRepository answers;
  private final FileAssetRepository files;
  private final JobApplicationAbuseProtection abuseProtection;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  @Autowired
  public PublicJobApplicationSubmissionService(
      JobPostRepository jobPosts,
      JobApplicationRepository applications,
      JobQuestionRepository questions,
      JobApplicationAnswerRepository answers,
      FileAssetRepository files,
      JobApplicationAbuseProtection abuseProtection,
      ApplicationEventPublisher events) {
    this(jobPosts, applications, questions, answers, files, abuseProtection, events,
        Clock.systemUTC());
  }

  PublicJobApplicationSubmissionService(
      JobPostRepository jobPosts,
      JobApplicationRepository applications,
      FileAssetRepository files,
      JobApplicationAbuseProtection abuseProtection,
      ApplicationEventPublisher events,
      Clock clock) {
    this(jobPosts, applications, null, null, files, abuseProtection, events, clock);
  }

  PublicJobApplicationSubmissionService(
      JobPostRepository jobPosts,
      JobApplicationRepository applications,
      JobQuestionRepository questions,
      JobApplicationAnswerRepository answers,
      FileAssetRepository files,
      JobApplicationAbuseProtection abuseProtection,
      ApplicationEventPublisher events,
      Clock clock) {
    this.jobPosts = Objects.requireNonNull(jobPosts, "jobPosts is required");
    this.applications = Objects.requireNonNull(applications, "applications is required");
    this.questions = questions;
    this.answers = answers;
    this.files = Objects.requireNonNull(files, "files is required");
    this.abuseProtection = Objects.requireNonNull(abuseProtection, "abuseProtection is required");
    this.events = Objects.requireNonNull(events, "events is required");
    this.clock = Objects.requireNonNull(clock, "clock is required");
  }

  @Transactional
  public PublicJobApplicationSubmissionResponse submit(
      PublicJobApplicationRequest request, String clientIp) {
    Objects.requireNonNull(request, "request is required");
    abuseProtection.verify(clientIp, request.captchaToken());

    JobPost job =
        jobPosts
            .findByIdAndStatusAndDeletedAtIsNull(request.jobPostId(), JobPostStatus.PUBLISHED)
            .filter(candidate -> candidate.isPubliclyOpen(clock.instant()))
            .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
    List<JobQuestion> publishedQuestions = questionList(job);
    List<ValidatedAnswer> validatedAnswers = validateAnswers(publishedQuestions, request.answers());
    validateCv(request.cvFileId(), job.getIkalCompanyId());
    Instant submittedAt = clock.instant();
    JobApplication application =
        applications.save(
            new JobApplication(
                job.getIkalCompanyId(),
                job.getId(),
                request.applicantName(),
                request.applicantEmail(),
                request.applicantPhone(),
                request.cvFileId(),
                request.coverLetter(),
                submittedAt));

    if (!validatedAnswers.isEmpty()) {
      if (answers == null) {
        throw new IllegalStateException("job application answer repository is unavailable");
      }
      answers.saveAll(validatedAnswers.stream()
          .map(answer -> new JobApplicationAnswer(job.getIkalCompanyId(), application.getId(),
              answer.question(), answer.values()))
          .toList());
    }

    events.publishEvent(
        new JobApplicationSubmittedEvent(
            application.getId(), job.getId(), job.getIkalCompanyId(), submittedAt));
    return new PublicJobApplicationSubmissionResponse(
        application.getId(), application.getJobPostId(),
        application.getStatus(), application.getSubmittedAt());
  }

  private List<JobQuestion> questionList(JobPost job) {
    return questions == null
        ? List.of()
        : questions.findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
            job.getId(), job.getIkalCompanyId());
  }

  private static List<ValidatedAnswer> validateAnswers(
      List<JobQuestion> questions, List<PublicJobApplicationAnswerRequest> submittedAnswers) {
    List<PublicJobApplicationAnswerRequest> requested = submittedAnswers == null
        ? List.of() : submittedAnswers;
    Map<java.util.UUID, JobQuestion> schema = new HashMap<>();
    questions.forEach(question -> schema.put(question.getId(), question));
    Set<java.util.UUID> seen = new HashSet<>();
    Map<java.util.UUID, ValidatedAnswer> validated = new HashMap<>();

    for (PublicJobApplicationAnswerRequest submitted : requested) {
      if (submitted == null || submitted.questionId() == null
          || !seen.add(submitted.questionId())) {
        throw new IllegalArgumentException("application question answers contain duplicates or invalid ids");
      }
      JobQuestion question = schema.get(submitted.questionId());
      if (question == null) {
        throw new IllegalArgumentException("application answer does not belong to the published job");
      }
      List<String> values = normalizeValues(question, submitted.values());
      validated.put(question.getId(), new ValidatedAnswer(question, values));
    }

    for (JobQuestion question : questions) {
      if (question.isRequired() && !validated.containsKey(question.getId())) {
        throw new IllegalArgumentException("a required application question was not answered");
      }
    }
    return questions.stream()
        .map(question -> validated.get(question.getId()))
        .filter(Objects::nonNull)
        .toList();
  }

  private static List<String> normalizeValues(JobQuestion question, List<String> rawValues) {
    if (rawValues == null || rawValues.isEmpty()) {
      throw new IllegalArgumentException("application answer value is required");
    }
    int maximumLength = question.getResponseType() == JobQuestionResponseType.SHORT_TEXT ? 500 : 4000;
    List<String> values = rawValues.stream().map(value -> {
      if (value == null || value.isBlank()) {
        throw new IllegalArgumentException("application answer value is required");
      }
      String normalized = value.trim();
      if (normalized.codePointCount(0, normalized.length()) > maximumLength
          || normalized.codePoints().anyMatch(Character::isISOControl)
          || com.ikal.ops.common.validation.DangerousHtmlDetection.containsDangerousHtml(normalized)) {
        throw new IllegalArgumentException("application answer value is invalid");
      }
      return normalized;
    }).toList();

    return switch (question.getResponseType()) {
      case SHORT_TEXT, LONG_TEXT -> {
        if (values.size() != 1) {
          throw new IllegalArgumentException("text questions accept exactly one answer");
        }
        yield values;
      }
      case BOOLEAN -> {
        if (values.size() != 1
            || !(values.getFirst().equalsIgnoreCase("true")
                || values.getFirst().equalsIgnoreCase("false"))) {
          throw new IllegalArgumentException("boolean questions accept true or false");
        }
        yield List.of(values.getFirst().toLowerCase(java.util.Locale.ROOT));
      }
      case SINGLE_CHOICE -> {
        if (values.size() != 1 || !question.getOptions().contains(values.getFirst())) {
          throw new IllegalArgumentException("single-choice answer is not a published option");
        }
        yield values;
      }
      case MULTIPLE_CHOICE -> {
        Set<String> distinct = new HashSet<>(values);
        if (distinct.size() != values.size()
            || !question.getOptions().containsAll(values)) {
          throw new IllegalArgumentException("multiple-choice answers are not published options");
        }
        yield values;
      }
    };
  }

  private record ValidatedAnswer(JobQuestion question, List<String> values) {
  }

  private void validateCv(java.util.UUID cvFileId, java.util.UUID ikalCompanyId) {
    if (cvFileId == null) {
      return;
    }
    files
        .findAccessibleByIdAndIkalCompanyId(cvFileId, ikalCompanyId)
        .filter(file -> file.getPurpose() == FilePurpose.CV)
        .filter(FileAsset::hasPassedVirusScan)
        .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
  }
}
