package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.InboxEvent;
import com.ikal.ops.integration.domain.InboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InboxEventRepository extends JpaRepository<InboxEvent, UUID> {
    Optional<InboxEvent> findByProviderAndExternalEventIdAndDeletedAtIsNull(
            String provider, String externalEventId);
    boolean existsByProviderAndExternalEventIdAndDeletedAtIsNull(
            String provider, String externalEventId);
    List<InboxEvent> findAllByStatusAndDeletedAtIsNullOrderByReceivedAtAsc(InboxStatus status);
}
