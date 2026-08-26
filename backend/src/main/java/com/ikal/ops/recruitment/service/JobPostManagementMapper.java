package com.ikal.ops.recruitment.service;

import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;
import java.util.List;

final class JobPostManagementMapper {
  private JobPostManagementMapper() {}

  static JobPostManagementResponse toResponse(JobPost job) {
    return new JobPostManagementResponse(
        job.getId(),
        job.getIkalCompanyId(),
        job.getTitleEn(),
        job.getTitleAr(),
        job.getDescriptionEn(),
        job.getDescriptionAr(),
        job.getRequirementsEn(),
        job.getRequirementsAr(),
        job.getJobType(),
        job.getStatus(),
        job.getPublishedAt(),
        job.getClosedAt(),
        job.getArchivedAt(),
        job.getBrandId(),
        job.getDepartmentId(),
        job.getOutletId(),
        job.getApplicationsOpenAt(),
        job.getApplicationsCloseAt(),
        job.getVersion() == null ? 0 : job.getVersion(),
        allowedActions(job));
  }

  private static List<String> allowedActions(JobPost job) {
    return switch (job.getStatus()) {
      case DRAFT -> List.of("EDIT", "PREVIEW", "PUBLISH", "ARCHIVE");
      case PUBLISHED -> List.of("PREVIEW", "CLOSE");
      case CLOSED -> List.of("PREVIEW", "ARCHIVE");
      case ARCHIVED -> List.of("PREVIEW");
    };
  }
}
