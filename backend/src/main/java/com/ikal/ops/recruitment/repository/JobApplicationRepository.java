package com.ikal.ops.recruitment.repository;

import com.ikal.ops.recruitment.domain.JobApplication;
import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {
    long countByIkalCompanyIdAndStatusInAndDeletedAtIsNull(
            UUID ikalCompanyId, java.util.Collection<JobApplicationStatus> statuses);

    Optional<JobApplication> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID ikalCompanyId);

    List<JobApplication> findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySubmittedAtDesc(
            UUID jobPostId, UUID ikalCompanyId);

    List<JobApplication> findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderBySubmittedAtDesc(
            UUID ikalCompanyId, JobApplicationStatus status);

    @Query("""
            select application from JobApplication application
            where application.ikalCompanyId = :ikalCompanyId
              and application.deletedAt is null
              and (:jobPostId is null or application.jobPostId = :jobPostId)
              and (:status is null or application.status = :status)
            order by application.submittedAt desc, application.id desc
            """)
    List<JobApplication> searchManagement(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("jobPostId") UUID jobPostId,
            @Param("status") JobApplicationStatus status);
}
