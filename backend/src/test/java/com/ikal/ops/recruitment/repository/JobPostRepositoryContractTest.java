package com.ikal.ops.recruitment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class JobPostRepositoryContractTest {

    @Test
    void exposesTenantSafeManagementLookupAndPublishedPublicQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(JobPostRepository.class);
        assertThat(JobPostRepository.class.getMethod(
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull", UUID.class, UUID.class)
                .getReturnType()).isEqualTo(Optional.class);
        assertThat(JobPostRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc", JobPostStatus.class)
                .getReturnType()).isEqualTo(List.class);
        assertThat(JobPostRepository.class.getMethod(
                "findByIdAndStatusAndDeletedAtIsNull", UUID.class, JobPostStatus.class)
                .getReturnType()).isEqualTo(Optional.class);
        assertThat(JobPostRepository.class.getMethod(
                "findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc", UUID.class)
                .getReturnType()).isEqualTo(List.class);
        assertThat(JobPost.class.getAnnotation(jakarta.persistence.Entity.class)).isNotNull();
    }
}
