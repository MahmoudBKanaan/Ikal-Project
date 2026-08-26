package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.InboxEvent;
import com.ikal.ops.integration.domain.InboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InboxEventRepository extends JpaRepository<InboxEvent, UUID> {
    Optional<InboxEvent> findByProviderAndExternalEventIdAndDeletedAtIsNull(
            String provider, String externalEventId);
    boolean existsByProviderAndExternalEventIdAndDeletedAtIsNull(
            String provider, String externalEventId);
    List<InboxEvent> findAllByStatusAndDeletedAtIsNullOrderByReceivedAtAsc(InboxStatus status);
    Optional<InboxEvent> findByIdAndDeletedAtIsNull(UUID id);
    Page<InboxEvent> findAllByDeletedAtIsNullOrderByReceivedAtDesc(Pageable pageable);
    long countByStatusAndDeletedAtIsNull(InboxStatus status);
}
