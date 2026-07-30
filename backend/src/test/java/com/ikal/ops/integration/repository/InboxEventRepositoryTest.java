package com.ikal.ops.integration.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.integration.domain.InboxStatus;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

@Tag("unit")
class InboxEventRepositoryTest {
    @Test
    void exposesIdempotencyAndSoftDeleteAwareProcessingQueries() throws Exception {
        assertThat(JpaRepository.class).isAssignableFrom(InboxEventRepository.class);
        assertThat(InboxEventRepository.class.getMethod(
                "findByProviderAndExternalEventIdAndDeletedAtIsNull",
                String.class, String.class).getReturnType()).isEqualTo(Optional.class);
        assertThat(InboxEventRepository.class.getMethod(
                "existsByProviderAndExternalEventIdAndDeletedAtIsNull",
                String.class, String.class).getReturnType()).isEqualTo(boolean.class);
        assertThat(InboxEventRepository.class.getMethod(
                "findAllByStatusAndDeletedAtIsNullOrderByReceivedAtAsc",
                InboxStatus.class).getReturnType()).isEqualTo(List.class);
    }
}
