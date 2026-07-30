package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.OutboxEvent;
import com.ikal.ops.integration.domain.OutboxStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {
    List<OutboxEvent> findAllByStatusInAndNextAttemptAtLessThanEqualAndDeletedAtIsNullOrderByNextAttemptAtAscCreatedAtAsc(
            Collection<OutboxStatus> statuses, Instant dueAt, Pageable page);
    List<OutboxEvent> findAllByAggregateTypeAndAggregateIdAndDeletedAtIsNullOrderByCreatedAtAsc(
            String aggregateType, UUID aggregateId);
}
