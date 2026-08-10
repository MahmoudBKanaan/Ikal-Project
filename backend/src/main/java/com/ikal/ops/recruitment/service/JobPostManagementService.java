package com.ikal.ops.recruitment.service;

import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.dto.CreateJobPostRequest;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import com.ikal.ops.recruitment.dto.UpdateJobPostRequest;
import com.ikal.ops.recruitment.repository.JobPostRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobPostManagementService {
    public static final String MANAGE_PERMISSION = "recruitment.manage";
    private final JobPostRepository jobs;
    private final PermissionService permissions;

    public JobPostManagementService(JobPostRepository jobs, PermissionService permissions) {
        this.jobs = Objects.requireNonNull(jobs, "jobs is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    @Transactional(readOnly = true)
    public List<JobPostManagementResponse> list(CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        return jobs.findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        user.ikalCompanyId())
                .stream()
                .map(JobPostManagementMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public JobPostManagementResponse get(UUID id, CurrentUser actor) {
        Objects.requireNonNull(id, "job id is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        return jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, user.ikalCompanyId())
                .map(JobPostManagementMapper::toResponse)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
    }

    @Transactional
    public JobPostManagementResponse create(CreateJobPostRequest request, CurrentUser actor) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        JobPost saved = jobs.save(new JobPost(user.ikalCompanyId(), request.titleEn(),
                request.titleAr(), request.descriptionEn(), request.descriptionAr(),
                request.requirementsEn(), request.requirementsAr(), request.jobType()));
        return JobPostManagementMapper.toResponse(saved);
    }

    @Transactional
    public JobPostManagementResponse update(UUID id, UpdateJobPostRequest request,
            CurrentUser actor) {
        Objects.requireNonNull(id, "job id is required");
        Objects.requireNonNull(request, "request is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, MANAGE_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        JobPost job = jobs.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("job"));
        job.updateContent(request.titleEn(), request.titleAr(), request.descriptionEn(),
                request.descriptionAr(), request.requirementsEn(), request.requirementsAr(),
                request.jobType());
        return JobPostManagementMapper.toResponse(jobs.save(job));
    }
}
