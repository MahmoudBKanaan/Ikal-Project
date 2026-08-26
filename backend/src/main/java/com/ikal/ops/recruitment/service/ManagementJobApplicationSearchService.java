package com.ikal.ops.recruitment.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.api.SortAllowlist;
import com.ikal.ops.common.api.SortDirection;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.recruitment.domain.ApplicationCvScanState;
import com.ikal.ops.recruitment.domain.Interview;
import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSearchCriteria;
import com.ikal.ops.recruitment.dto.ManagementJobApplicationSummary;
import com.ikal.ops.recruitment.repository.InterviewRepository;
import com.ikal.ops.recruitment.repository.JobApplicationRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.RecruitmentApplicationPiiPolicy;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Restricted, tenant-scoped management search over applicant PII. */
@Service
public class ManagementJobApplicationSearchService {
  static final SortAllowlist SORT =
      SortAllowlist.builder()
          .allow("submittedAt")
          .allow("status")
          .allow("applicantName")
          .defaultSort("submittedAt", SortDirection.DESC)
          .build();

  private final JobApplicationRepository applications;
  private final FileAssetRepository files;
  private final InterviewRepository interviews;
  private final RecruitmentApplicationPiiPolicy piiPolicy;

  public ManagementJobApplicationSearchService(
      JobApplicationRepository applications,
      FileAssetRepository files,
      InterviewRepository interviews,
      RecruitmentApplicationPiiPolicy piiPolicy) {
    this.applications = Objects.requireNonNull(applications, "applications is required");
    this.files = Objects.requireNonNull(files, "files is required");
    this.interviews = Objects.requireNonNull(interviews, "interviews is required");
    this.piiPolicy = Objects.requireNonNull(piiPolicy, "piiPolicy is required");
  }

  @Transactional(readOnly = true)
  public PageResponse<ManagementJobApplicationSummary> search(
      ManagementJobApplicationSearchCriteria criteria,
      PaginationRequest pagination,
      String sortBy,
      String sortDirection,
      CurrentUser actor) {
    CurrentUser user = Objects.requireNonNull(actor, "actor is required");
    Objects.requireNonNull(pagination, "pagination is required");
    ManagementJobApplicationSearchCriteria filters =
        criteria == null ? ManagementJobApplicationSearchCriteria.unfiltered() : criteria;
    piiPolicy.requireRead(user, user.ikalCompanyId());
    Integer cvPresence = presence(filters.hasCv());
    FileScanStatus cvScanStatus = null;
    if (filters.cvScanStatus() == ApplicationCvScanState.NONE) {
      cvPresence = 0;
    } else if (filters.cvScanStatus() != null) {
      cvScanStatus = filters.cvScanStatus().toFileScanStatus();
    }
    Sort stableSort = SORT.toSpringSort(sortBy, sortDirection).and(Sort.by("id").descending());
    Page<JobApplication> page =
        applications.searchManagement(
            user.ikalCompanyId(),
            filters.jobPostId(),
            filters.status(),
            cvPresence,
            cvScanStatus,
            presence(filters.hasInterview()),
            filters.interviewStatus(),
            pagination.toPageable(stableSort));
    Map<UUID, FileAsset> cvById = loadCvFiles(user.ikalCompanyId(), page.getContent());
    Map<UUID, Interview> interviewByApplication =
        loadLatestInterviews(user.ikalCompanyId(), page.getContent());
    return PageResponse.from(
        page,
        application ->
            ManagementJobApplicationSummary.from(
                application,
                application.getCvFileId() == null ? null : cvById.get(application.getCvFileId()),
                interviewByApplication.get(application.getId())));
  }

  private Map<UUID, FileAsset> loadCvFiles(UUID companyId, List<JobApplication> rows) {
    List<UUID> cvIds =
        rows.stream().map(JobApplication::getCvFileId).filter(Objects::nonNull).distinct().toList();
    if (cvIds.isEmpty()) {
      return Map.of();
    }
    Map<UUID, FileAsset> byId = new HashMap<>();
    for (FileAsset file : files.findAccessibleByIdsAndIkalCompanyId(cvIds, companyId)) {
      byId.put(file.getId(), file);
    }
    return byId;
  }

  private Map<UUID, Interview> loadLatestInterviews(UUID companyId, List<JobApplication> rows) {
    List<UUID> applicationIds = rows.stream().map(JobApplication::getId).toList();
    if (applicationIds.isEmpty()) {
      return Map.of();
    }
    Map<UUID, Interview> latest = new HashMap<>();
    Comparator<Interview> order =
        Comparator.comparing(Interview::getScheduledAt).thenComparing(Interview::getId);
    for (Interview interview :
        interviews.findAllByApplicationIdInAndIkalCompanyIdAndDeletedAtIsNull(
            applicationIds, companyId)) {
      latest.merge(
          interview.getApplicationId(),
          interview,
          (current, candidate) -> order.compare(current, candidate) >= 0 ? current : candidate);
    }
    return latest;
  }

  private static Integer presence(Boolean value) {
    if (value == null) {
      return null;
    }
    return value ? 1 : 0;
  }
}
