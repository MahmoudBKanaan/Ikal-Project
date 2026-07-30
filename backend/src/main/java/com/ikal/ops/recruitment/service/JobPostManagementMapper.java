package com.ikal.ops.recruitment.service;

import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.dto.JobPostManagementResponse;

final class JobPostManagementMapper {
    private JobPostManagementMapper() {
    }

    static JobPostManagementResponse toResponse(JobPost job) {
        return new JobPostManagementResponse(job.getId(), job.getIkalCompanyId(),
                job.getTitleEn(), job.getTitleAr(), job.getDescriptionEn(), job.getDescriptionAr(),
                job.getRequirementsEn(), job.getRequirementsAr(), job.getJobType(), job.getStatus(),
                job.getPublishedAt(), job.getClosedAt());
    }
}
