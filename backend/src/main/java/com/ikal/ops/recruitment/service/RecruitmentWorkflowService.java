package com.ikal.ops.recruitment.service;

import static com.ikal.ops.recruitment.dto.RecruitmentWorkflowDtos.*;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.repository.OutboxEventRepository;
import com.ikal.ops.recruitment.domain.*;
import com.ikal.ops.recruitment.repository.*;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import jakarta.persistence.OptimisticLockException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecruitmentWorkflowService {
  public static final String JOB_MANAGE = "recruitment.job.manage";
  public static final String APPLICATION_MANAGE = "recruitment.application.manage";
  private final JobPostRepository jobs;
  private final JobApplicationRepository applications;
  private final JobQuestionRepository questions;
  private final InterviewRepository interviews;
  private final ApplicantCommunicationRepository communications;
  private final RecruitmentCommandReceiptRepository receipts;
  private final OutboxEventRepository outbox;
  private final PermissionService permissions;
  private final AuditService audits;
  private final Clock clock;

  public RecruitmentWorkflowService(
      JobPostRepository jobs,
      JobApplicationRepository applications,
      JobQuestionRepository questions,
      InterviewRepository interviews,
      ApplicantCommunicationRepository communications,
      RecruitmentCommandReceiptRepository receipts,
      OutboxEventRepository outbox,
      PermissionService permissions,
      AuditService audits,
      Clock clock) {
    this.jobs = jobs;
    this.applications = applications;
    this.questions = questions;
    this.interviews = interviews;
    this.communications = communications;
    this.receipts = receipts;
    this.outbox = outbox;
    this.permissions = permissions;
    this.audits = audits;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<JobQuestionResponse> listQuestions(UUID jobId, CurrentUser user) {
    authorize(user, JOB_MANAGE);
    loadJob(jobId, user);
    return questionResponses(jobId, user);
  }

  @Transactional
  public JobQuestionResponse createQuestion(
      UUID jobId, JobQuestionRequest request, String key, CurrentUser user) {
    authorize(user, JOB_MANAGE);
    requireDraft(loadJob(jobId, user));
    String fp = fingerprint("create-question:" + jobId, request);
    UUID replay = replay(user, key, "create-question", fp);
    if (replay != null) return JobQuestionResponse.from(loadQuestion(replay, user));
    JobQuestion question =
        new JobQuestion(
            user.ikalCompanyId(),
            jobId,
            request.promptEn(),
            request.promptAr(),
            request.responseType(),
            request.required(),
            request.options(),
            request.sortOrder());
    question.markCreated(user.userId());
    JobQuestion saved = questions.save(question);
    audit(user, "recruitment.question.created", "JOB_QUESTION", saved.getId());
    receipt(user, key, "create-question", fp, saved.getId());
    return JobQuestionResponse.from(saved);
  }

  @Transactional
  public JobQuestionResponse updateQuestion(
      UUID id, JobQuestionRequest request, String key, CurrentUser user) {
    authorize(user, JOB_MANAGE);
    String fp = fingerprint("update-question:" + id, request);
    UUID replay = replay(user, key, "update-question", fp);
    if (replay != null) return JobQuestionResponse.from(loadQuestion(replay, user));
    JobQuestion question = loadQuestion(id, user);
    requireDraft(loadJob(question.getJobPostId(), user));
    requireVersion(question.getVersion(), request.version());
    question.update(
        request.promptEn(),
        request.promptAr(),
        request.responseType(),
        request.required(),
        request.options());
    question.changeSortOrder(request.sortOrder());
    question.markUpdated(user.userId());
    questions.save(question);
    questions.flush();
    audit(user, "recruitment.question.updated", "JOB_QUESTION", id);
    receipt(user, key, "update-question", fp, id);
    return JobQuestionResponse.from(question);
  }

  @Transactional
  public List<JobQuestionResponse> reorderQuestions(
      UUID jobId, JobQuestionReorderRequest request, String key, CurrentUser user) {
    authorize(user, JOB_MANAGE);
    requireDraft(loadJob(jobId, user));
    String fp = fingerprint("reorder-questions:" + jobId, request);
    UUID replay = replay(user, key, "reorder-questions", fp);
    if (replay != null) return questionResponses(replay, user);
    List<JobQuestion> current =
        questions.findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
            jobId, user.ikalCompanyId());
    List<UUID> ordered = List.copyOf(request.questionIds());
    Set<UUID> ids = new HashSet<>(ordered);
    if (ids.size() != ordered.size()
        || current.size() != ordered.size()
        || !ids.equals(current.stream().map(JobQuestion::getId).collect(Collectors.toSet())))
      throw new IllegalArgumentException(
          "questionIds must contain every job question exactly once");
    Map<UUID, JobQuestion> byId =
        current.stream().collect(Collectors.toMap(JobQuestion::getId, Function.identity()));
    for (int index = 0; index < ordered.size(); index++) {
      JobQuestion question = byId.get(ordered.get(index));
      question.changeSortOrder(index);
      question.markUpdated(user.userId());
    }
    questions.saveAll(current);
    questions.flush();
    audit(user, "recruitment.questions.reordered", "JOB_POST", jobId);
    receipt(user, key, "reorder-questions", fp, jobId);
    return questionResponses(jobId, user);
  }

  @Transactional
  public void deleteQuestion(UUID id, Long version, String key, CurrentUser user) {
    authorize(user, JOB_MANAGE);
    JobQuestion question = loadQuestion(id, user);
    requireDraft(loadJob(question.getJobPostId(), user));
    requireVersion(question.getVersion(), version);
    String fp = fingerprint("delete-question:" + id, version);
    UUID replay = replay(user, key, "delete-question", fp);
    if (replay != null) return;
    question.markDeleted(user.userId());
    questions.save(question);
    audit(user, "recruitment.question.deleted", "JOB_QUESTION", id);
    receipt(user, key, "delete-question", fp, id);
  }

  @Transactional(readOnly = true)
  public List<InterviewResponse> listInterviews(UUID applicationId, CurrentUser user) {
    authorize(user, APPLICATION_MANAGE);
    loadApplication(applicationId, user);
    return interviewResponses(applicationId, user);
  }

  @Transactional
  public InterviewResponse createInterview(
      UUID applicationId, InterviewRequest request, String key, CurrentUser user) {
    authorize(user, APPLICATION_MANAGE);
    loadApplication(applicationId, user);
    if (request.status() != InterviewStatus.SCHEDULED)
      throw new IllegalArgumentException("new interviews must be SCHEDULED");
    String fp = fingerprint("create-interview:" + applicationId, request);
    UUID replay = replay(user, key, "create-interview", fp);
    if (replay != null) return InterviewResponse.from(loadInterview(replay, user));
    Interview interview =
        new Interview(
            user.ikalCompanyId(),
            applicationId,
            request.scheduledAt(),
            request.location(),
            request.meetingUrl(),
            request.notes());
    interview.markCreated(user.userId());
    Interview saved = interviews.save(interview);
    outbox.save(
        new OutboxEvent(
            "Interview",
            saved.getId(),
            "Recruitment.InterviewScheduled",
            eventPayload(saved.getId(), applicationId)));
    audit(user, "recruitment.interview.scheduled", "INTERVIEW", saved.getId());
    receipt(user, key, "create-interview", fp, saved.getId());
    return InterviewResponse.from(saved);
  }

  @Transactional
  public InterviewResponse updateInterview(
      UUID id, InterviewRequest request, String key, CurrentUser user) {
    authorize(user, APPLICATION_MANAGE);
    String fp = fingerprint("update-interview:" + id, request);
    UUID replay = replay(user, key, "update-interview", fp);
    if (replay != null) return InterviewResponse.from(loadInterview(replay, user));
    Interview interview = loadInterview(id, user);
    InterviewStatus before = interview.getStatus();
    interview.update(
        request.scheduledAt(),
        request.location(),
        request.meetingUrl(),
        request.notes(),
        request.status());
    interview.markUpdated(user.userId());
    interviews.save(interview);
    outbox.save(
        new OutboxEvent(
            "Interview",
            id,
            "Recruitment.InterviewUpdated",
            eventPayload(id, interview.getApplicationId())));
    audit(
        user,
        "recruitment.interview.updated." + before.name().toLowerCase(Locale.ROOT),
        "INTERVIEW",
        id);
    receipt(user, key, "update-interview", fp, id);
    return InterviewResponse.from(interview);
  }

  @Transactional
  public ApplicantCommunicationResponse sendCommunication(
      UUID applicationId, ApplicantCommunicationRequest request, String key, CurrentUser user) {
    authorize(user, APPLICATION_MANAGE);
    loadApplication(applicationId, user);
    String fp = fingerprint("send-applicant-message:" + applicationId, request);
    UUID replay = replay(user, key, "send-applicant-message", fp);
    if (replay != null) return ApplicantCommunicationResponse.from(loadCommunication(replay, user));
    ApplicantCommunication communication =
        new ApplicantCommunication(
            user.ikalCompanyId(),
            applicationId,
            request.channel(),
            request.subjectEn(),
            request.subjectAr(),
            request.bodyEn(),
            request.bodyAr(),
            clock.instant());
    communication.markCreated(user.userId());
    ApplicantCommunication saved = communications.save(communication);
    outbox.save(
        new OutboxEvent(
            "ApplicantCommunication",
            saved.getId(),
            "Recruitment.ApplicantCommunicationRequested",
            eventPayload(saved.getId(), applicationId)));
    audit(
        user,
        "recruitment.applicant.communication.queued",
        "APPLICANT_COMMUNICATION",
        saved.getId());
    receipt(user, key, "send-applicant-message", fp, saved.getId());
    return ApplicantCommunicationResponse.from(saved);
  }

  private List<JobQuestionResponse> questionResponses(UUID jobId, CurrentUser user) {
    return questions
        .findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
            jobId, user.ikalCompanyId())
        .stream()
        .map(JobQuestionResponse::from)
        .toList();
  }

  private List<InterviewResponse> interviewResponses(UUID applicationId, CurrentUser user) {
    return interviews
        .findAllByApplicationIdAndIkalCompanyIdAndDeletedAtIsNullOrderByScheduledAtAsc(
            applicationId, user.ikalCompanyId())
        .stream()
        .map(InterviewResponse::from)
        .toList();
  }

  private JobPost loadJob(UUID id, CurrentUser user) {
    return jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("job"));
  }

  private JobApplication loadApplication(UUID id, CurrentUser user) {
    return applications
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("job_application"));
  }

  private JobQuestion loadQuestion(UUID id, CurrentUser user) {
    return questions
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("job_question"));
  }

  private Interview loadInterview(UUID id, CurrentUser user) {
    return interviews
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("interview"));
  }

  private ApplicantCommunication loadCommunication(UUID id, CurrentUser user) {
    return communications
        .findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> missing("applicant_communication"));
  }

  private void authorize(CurrentUser user, String permission) {
    permissions.require(user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
  }

  private void audit(CurrentUser user, String action, String type, UUID id) {
    audits.record(AuditCommand.of(user.ikalCompanyId(), null, user.userId(), action, type, id));
  }

  private UUID replay(CurrentUser user, String key, String operation, String fp) {
    String normalized = requireKey(key);
    return receipts
        .findByCompanyIdAndKey(user.ikalCompanyId(), normalized)
        .map(
            value -> {
              if (!value.getOperation().equals(operation) || !value.getFingerprint().equals(fp))
                throw new IllegalStateException(
                    "Idempotency-Key was reused with a different recruitment command");
              return value.getResourceId();
            })
        .orElse(null);
  }

  private void receipt(CurrentUser user, String key, String operation, String fp, UUID id) {
    receipts.save(
        new RecruitmentCommandReceipt(
            user.ikalCompanyId(), requireKey(key), operation, fp, id, clock.instant()));
  }

  private static String requireKey(String key) {
    if (key == null || !key.trim().matches("[A-Za-z0-9._:-]{8,128}"))
      throw new IllegalArgumentException(
          "Idempotency-Key is required and must be 8-128 safe characters");
    return key.trim();
  }

  private static String fingerprint(String operation, Object request) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256")
                  .digest(
                      (operation + "|" + Objects.toString(request, ""))
                          .getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException(exception);
    }
  }

  private static String eventPayload(UUID resourceId, UUID applicationId) {
    return "{\"resourceId\":\"" + resourceId + "\",\"applicationId\":\"" + applicationId + "\"}";
  }

  private static NotFoundOrAccessDeniedException missing(String resource) {
    return NotFoundOrAccessDeniedException.forResource(resource);
  }

  private static void requireDraft(JobPost job) {
    if (job.getStatus() != JobPostStatus.DRAFT)
      throw new IllegalStateException("job questions may only change while the job is DRAFT");
  }

  private static void requireVersion(Long current, Long expected) {
    long actual = current == null ? 0 : current;
    if (expected == null || actual != expected)
      throw new OptimisticLockException("Job question version is stale");
  }
}
