package com.ikal.ops.recruitment.service;

import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.repository.DepartmentRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobQuestion;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.PublicJobResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.recruitment.repository.JobQuestionRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import jakarta.persistence.OptimisticLockException;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobPostManagementService {
  public static final String MANAGE_PERMISSION = "recruitment.job.manage";
  private final JobPostRepository jobs;
  private final PermissionService permissions;
  private final JobQuestionRepository questions;
  private final BrandRepository brands;
  private final DepartmentRepository departments;
  private final OutletRepository outlets;
  private final Clock clock;

  public JobPostManagementService(JobPostRepository jobs, PermissionService permissions) {
    this(jobs, permissions, null, null, null, null, Clock.systemUTC());
  }

  @org.springframework.beans.factory.annotation.Autowired
  public JobPostManagementService(
      JobPostRepository jobs,
      PermissionService permissions,
      JobQuestionRepository questions,
      BrandRepository brands,
      DepartmentRepository departments,
      OutletRepository outlets,
      Clock clock) {
    this.jobs = Objects.requireNonNull(jobs, "jobs is required");
    this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    this.questions = questions;
    this.brands = brands;
    this.departments = departments;
    this.outlets = outlets;
    this.clock = Objects.requireNonNull(clock, "clock is required");
  }

  @Transactional(readOnly = true)
  public List<JobPostManagementResponse> list(CurrentUser actor) {
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    requireAnyScope(user);
    return jobs
        .findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(user.ikalCompanyId())
        .stream()
        .filter(job -> canAccess(job, user))
        .map(JobPostManagementMapper::toResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public JobPostManagementResponse get(UUID id, CurrentUser actor) {
    Objects.requireNonNull(id, "job id is required");
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    JobPost job = find(id, user);
    requireAccess(job, user);
    return JobPostManagementMapper.toResponse(job);
  }

  @Transactional
  public JobPostManagementResponse create(CreateJobPostRequest request, CurrentUser actor) {
    Objects.requireNonNull(request, "request is required");
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    validateScope(request.brandId(), request.departmentId(), request.outletId(), user);
    requireRequestedScope(request.brandId(), request.departmentId(), request.outletId(), user);
    JobPost saved =
        jobs.saveAndFlush(
            new JobPost(
                user.ikalCompanyId(),
                request.titleEn(),
                request.titleAr(),
                request.descriptionEn(),
                request.descriptionAr(),
                request.requirementsEn(),
                request.requirementsAr(),
                request.jobType(),
                request.brandId(),
                request.departmentId(),
                request.outletId(),
                request.applicationsOpenAt(),
                request.applicationsCloseAt()));
    if (!request.questions().isEmpty()) {
      if (questions == null) {
        throw new IllegalStateException("job question persistence is unavailable");
      }
      questions.saveAllAndFlush(
          request.questions().stream()
              .map(
                  input -> {
                    JobQuestion question =
                        new JobQuestion(
                            user.ikalCompanyId(),
                            saved.getId(),
                            input.promptEn(),
                            input.promptAr(),
                            input.responseType(),
                            input.required(),
                            input.options(),
                            input.sortOrder());
                    question.markCreated(user.userId());
                    return question;
                  })
              .toList());
    }
    return JobPostManagementMapper.toResponse(saved);
  }

  @Transactional
  public JobPostManagementResponse update(
      UUID id, UpdateJobPostRequest request, CurrentUser actor) {
    Objects.requireNonNull(id, "job id is required");
    Objects.requireNonNull(request, "request is required");
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    JobPost job = find(id, user);
    requireAccess(job, user);
    requireVersion(job, request.version());
    validateScope(request.brandId(), request.departmentId(), request.outletId(), user);
    requireRequestedScope(request.brandId(), request.departmentId(), request.outletId(), user);
    job.updateContent(
        request.titleEn(),
        request.titleAr(),
        request.descriptionEn(),
        request.descriptionAr(),
        request.requirementsEn(),
        request.requirementsAr(),
        request.jobType(),
        request.brandId(),
        request.departmentId(),
        request.outletId(),
        request.applicationsOpenAt(),
        request.applicationsCloseAt());
    jobs.save(job);
    jobs.flush();
    return JobPostManagementMapper.toResponse(job);
  }

  @Transactional
  public JobPostManagementResponse publish(UUID id, long version, CurrentUser actor) {
    JobPost job = loadManaged(id, actor);
    requireVersion(job, version);
    job.publish(clock.instant());
    jobs.save(job);
    jobs.flush();
    return JobPostManagementMapper.toResponse(job);
  }

  @Transactional
  public JobPostManagementResponse close(UUID id, long version, CurrentUser actor) {
    JobPost job = loadManaged(id, actor);
    requireVersion(job, version);
    job.close(clock.instant());
    jobs.save(job);
    jobs.flush();
    return JobPostManagementMapper.toResponse(job);
  }

  @Transactional
  public JobPostManagementResponse archive(UUID id, long version, CurrentUser actor) {
    JobPost job = loadManaged(id, actor);
    requireVersion(job, version);
    job.archive(clock.instant());
    jobs.save(job);
    jobs.flush();
    return JobPostManagementMapper.toResponse(job);
  }

  @Transactional(readOnly = true)
  public PublicJobResponse preview(UUID id, String locale, CurrentUser actor) {
    JobPost job = loadManaged(id, actor);
    return PublicJobQueryService.toResponse(
        job,
        questions == null
            ? List.of()
            : questions.findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
                id, actor.ikalCompanyId()),
        locale);
  }

  private JobPost loadManaged(UUID id, CurrentUser actor) {
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    JobPost job = find(id, user);
    requireAccess(job, user);
    return job;
  }

  private JobPost find(UUID id, CurrentUser user) {
    return jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
        .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
  }

  private void requireAnyScope(CurrentUser user) {
    if (user.scopes().isEmpty()
        || user.isCeo()
        || user.scopes().stream().anyMatch(scope ->
            scope.type() == ScopeType.IKAL_COMPANY
                && scope.resourceId().equals(user.ikalCompanyId()))) {
      permissions.require(user, MANAGE_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
    } else if (!user.hasPermission(MANAGE_PERMISSION)) {
      permissions.require(user, MANAGE_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }
  }

  private boolean canAccess(JobPost job, CurrentUser user) {
    if (job.getOutletId() != null)
      return permissions.hasPermission(
          user, MANAGE_PERMISSION, RequiredScope.outlet(job.getOutletId()));
    if (job.getDepartmentId() != null)
      return permissions.hasPermission(
          user, MANAGE_PERMISSION, RequiredScope.of(ScopeType.DEPARTMENT, job.getDepartmentId()));
    if (job.getBrandId() != null)
      return permissions.hasPermission(
          user, MANAGE_PERMISSION, RequiredScope.brand(job.getBrandId()));
    return user.hasPermission(MANAGE_PERMISSION);
  }

  private void requireAccess(JobPost job, CurrentUser user) {
    if (job.getOutletId() == null && job.getDepartmentId() == null && job.getBrandId() == null) {
      permissions.require(user, MANAGE_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
      return;
    }
    if (!canAccess(job, user)) {
      throw NotFoundOrAccessDeniedException.forResource("job");
    }
  }

  private void requireRequestedScope(
      UUID brandId, UUID departmentId, UUID outletId, CurrentUser user) {
    if (outletId != null)
      permissions.require(user, MANAGE_PERMISSION, RequiredScope.outlet(outletId));
    else if (departmentId != null)
      permissions.require(
          user, MANAGE_PERMISSION, RequiredScope.of(ScopeType.DEPARTMENT, departmentId));
    else if (brandId != null)
      permissions.require(user, MANAGE_PERMISSION, RequiredScope.brand(brandId));
    else
      permissions.require(user, MANAGE_PERMISSION, RequiredScope.ikalCompany(user.ikalCompanyId()));
  }

  private void validateScope(UUID brandId, UUID departmentId, UUID outletId, CurrentUser user) {
    if (brands != null
        && brandId != null
        && brands
            .findAccessibleById(brandId)
            .filter(value -> user.ikalCompanyId().equals(value.getIkalCompanyId()))
            .isEmpty()) throw NotFoundOrAccessDeniedException.forResource("brand");
    if (departments != null
        && departmentId != null
        && departments.findAccessibleById(departmentId, user.ikalCompanyId()).isEmpty())
      throw NotFoundOrAccessDeniedException.forResource("department");
    if (outlets != null
        && outletId != null
        && outlets
            .findAccessibleById(outletId)
            .filter(value -> user.ikalCompanyId().equals(value.getIkalCompanyId()))
            .isEmpty()) throw NotFoundOrAccessDeniedException.forResource("outlet");
  }

  private static void requireVersion(JobPost job, Long expected) {
    long actual = job.getVersion() == null ? 0 : job.getVersion();
    if (expected == null || actual != expected)
      throw new OptimisticLockException("Job post version is stale");
  }
}
