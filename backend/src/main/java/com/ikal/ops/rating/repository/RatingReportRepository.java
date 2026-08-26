package com.ikal.ops.rating.repository;

import com.ikal.ops.rating.domain.RatingReport;
import com.ikal.ops.rating.domain.RatingReportStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingReportRepository extends JpaRepository<RatingReport, UUID> {
    List<RatingReport> findAllByRatingIdAndDeletedAtIsNullOrderByCreatedAtAscIdAsc(UUID ratingId);
    List<RatingReport> findAllByRatingIdAndStatusAndDeletedAtIsNull(UUID ratingId, RatingReportStatus status);
    long countByRatingIdAndDeletedAtIsNull(UUID ratingId);
    long countByRatingIdAndStatusAndDeletedAtIsNull(UUID ratingId, RatingReportStatus status);
    Optional<RatingReport> findByRatingIdAndReporterCustomerIdAndDeletedAtIsNull(UUID ratingId, UUID reporterCustomerId);
}
