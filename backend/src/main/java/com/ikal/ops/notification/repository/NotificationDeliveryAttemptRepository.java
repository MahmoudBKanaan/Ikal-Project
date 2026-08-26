package com.ikal.ops.notification.repository;

import com.ikal.ops.notification.domain.NotificationDeliveryAttempt;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationDeliveryAttemptRepository
        extends JpaRepository<NotificationDeliveryAttempt, UUID> {
    Page<NotificationDeliveryAttempt> findAllByDispatchIdOrderByAttemptNumberDesc(
            UUID dispatchId, Pageable pageable);
}
