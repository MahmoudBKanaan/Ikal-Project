package com.ikal.ops.recruitment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.domain.JobApplicationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class JobApplicationRepositoryContractTest {

  @Test
  void exposesOnlyTenantAndSoftDeleteAwareManagementQueries() throws Exception {
    assertThat(JpaRepository.class).isAssignableFrom(JobApplicationRepository.class);
    assertThat(
            JobApplicationRepository.class
                .getMethod("findByIdAndIkalCompanyIdAndDeletedAtIsNull", UUID.class, UUID.class)
                .getReturnType())
        .isEqualTo(Optional.class);
    assertThat(
            JobApplicationRepository.class
                .getMethod(
                    "findAllByJobPostIdAndIkalCompanyIdAndDeletedAtIsNullOrderBySubmittedAtDesc",
                    UUID.class,
                    UUID.class)
                .getReturnType())
        .isEqualTo(List.class);
    assertThat(
            JobApplicationRepository.class
                .getMethod(
                    "findAllByIkalCompanyIdAndStatusAndDeletedAtIsNullOrderBySubmittedAtDesc",
                    UUID.class,
                    JobApplicationStatus.class)
                .getReturnType())
        .isEqualTo(List.class);
    assertThat(
            JobApplicationRepository.class
                .getMethod(
                    "searchManagement",
                    UUID.class,
                    UUID.class,
                    JobApplicationStatus.class,
                    Integer.class,
                    com.ikal.ops.file.domain.FileScanStatus.class,
                    Integer.class,
                    com.ikal.ops.recruitment.domain.InterviewStatus.class,
                    org.springframework.data.domain.Pageable.class)
                .getReturnType())
        .isEqualTo(org.springframework.data.domain.Page.class);
  }
}
