package com.ikal.ops.rating.repository;

import com.ikal.ops.rating.domain.RatingModerationHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RatingModerationHistoryRepository extends JpaRepository<RatingModerationHistory, UUID> {
    List<RatingModerationHistory> findAllByRatingIdOrderByChangedAtAscIdAsc(UUID ratingId);
}
