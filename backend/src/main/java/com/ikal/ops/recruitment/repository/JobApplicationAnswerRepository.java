package com.ikal.ops.recruitment.repository;

import com.ikal.ops.recruitment.domain.JobApplicationAnswer;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobApplicationAnswerRepository extends JpaRepository<JobApplicationAnswer, UUID> {
    List<JobApplicationAnswer> findAllByJobApplicationIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
            UUID jobApplicationId, UUID companyId);
}
