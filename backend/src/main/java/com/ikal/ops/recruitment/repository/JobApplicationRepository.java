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

  Optional<JobApplication> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

  List<JobApplication> findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySubmittedAtDesc(
      UUID jobPostId, UUID ikalCompanyId);

  List<JobApplication> findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderBySubmittedAtDesc(
      UUID ikalCompanyId, JobApplicationStatus status);

  @Query(
      """
      select application from JobApplication application
      where application.ikalCompanyId = :ikalCompanyId
        and application.deletedAt is null
        and (:jobPostId is null or application.jobPostId = :jobPostId)
        and (:status is null or application.status = :status)
        and (:cvPresence is null
             or (:cvPresence = 1 and application.cvFileId is not null)
             or (:cvPresence = 0 and application.cvFileId is null))
        and (:cvScanStatus is null or exists (
              select 1 from com.ikal.ops.file.domain.FileAsset file
              where file.id = application.cvFileId
                and file.ikalCompanyId = :ikalCompanyId
                and file.deletedAt is null
                and file.scanStatus = :cvScanStatus))
        and (:interviewPresence is null
             or (:interviewPresence = 1 and exists (
                  select 1 from Interview interview
                  where interview.applicationId = application.id
                    and interview.ikalCompanyId = :ikalCompanyId
                    and interview.deletedAt is null))
             or (:interviewPresence = 0 and not exists (
                  select 1 from Interview interview
                  where interview.applicationId = application.id
                    and interview.ikalCompanyId = :ikalCompanyId
                    and interview.deletedAt is null)))
        and (:interviewStatus is null or exists (
              select 1 from Interview interview
              where interview.applicationId = application.id
                and interview.ikalCompanyId = :ikalCompanyId
                and interview.deletedAt is null
                and interview.status = :interviewStatus))
      """)
  org.springframework.data.domain.Page<JobApplication> searchManagement(
      @Param("ikalCompanyId") UUID ikalCompanyId,
      @Param("jobPostId") UUID jobPostId,
      @Param("status") JobApplicationStatus status,
      @Param("cvPresence") Integer cvPresence,
      @Param("cvScanStatus") com.ikal.ops.file.domain.FileScanStatus cvScanStatus,
      @Param("interviewPresence") Integer interviewPresence,
      @Param("interviewStatus") com.ikal.ops.recruitment.domain.InterviewStatus interviewStatus,
      org.springframework.data.domain.Pageable pageable);
}
