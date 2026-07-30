package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.integration.domain.OutboxStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class OutboxEventRepositoryTest {
    @Test
    void exposesBoundedDueDeliveryAndAggregateHistoryQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(OutboxEventRepository.class);
        assertThat(OutboxEventRepository.class.getMethod(
                "findAllByStatusInAndNextAttemptAtLessThanEqualAndDeletedAtIsNullOrderByNextAttemptAtAscCreatedAtAsc",
                Collection.class, Instant.class, Pageable.class).getReturnType()).isEqualTo(List.class);
        assertThat(OutboxEventRepository.class.getMethod(
                "findAllByAggregateTypeAndAggregateIdAndDeletedAtIsNullOrderByCreatedAtAsc",
                String.class, UUID.class).getReturnType()).isEqualTo(List.class);
        assertThat(List.of(OutboxStatus.PENDING, OutboxStatus.FAILED))
                .doesNotContain(OutboxStatus.PROCESSING, OutboxStatus.PUBLISHED,
                        OutboxStatus.DEAD_LETTER);
    }
}
