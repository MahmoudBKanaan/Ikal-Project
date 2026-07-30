package com.ikal.ops.recruitment.repository;

import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.recruitment.domain.JobPost;
import com.ikal.ops.recruitment.domain.JobPostStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobPostRepository extends JpaRepository<JobPost, UUID> {
    Optional<JobPost> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

    Optional<JobPost> findByIdAndStatusAndDeletedAtIsNull(UUID id, JobPostStatus status);

    List<JobPost> findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
            JobPostStatus status);

    @Query("""
            select job from JobPost job
            where job.status = com.ikal.ops.recruitment.domain.JobPostStatus.PUBLISHED
              and job.publishedAt is not null
              and job.deletedAt is null
              and (cast(:normalizedQuery as string) is null
                   or job.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
            order by job.publishedAt desc
            """)
    List<JobPost> searchPublishedNormalized(
            @Param("normalizedQuery") String normalizedQuery);

    default List<JobPost> searchPublished(String query) {
        String normalizedQuery = query == null
                ? null
                : ArabicSearchNormalizer.normalizeForSearch(query);
        return searchPublishedNormalized(normalizedQuery);
    }

    List<JobPost> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID ikalCompanyId);
}
