package com.ikal.ops.recruitment.repository;

import com.ikal.ops.recruitment.domain.JobQuestion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobQuestionRepository extends JpaRepository<JobQuestion, UUID> {
    List<JobQuestion> findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySortOrderAsc(
            UUID jobPostId, UUID companyId);
    Optional<JobQuestion> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
}
