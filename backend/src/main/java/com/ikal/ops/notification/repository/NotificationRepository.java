package com.ikal.ops.notification.repository;

import com.ikal.ops.notification.domain.Notification;
import com.ikal.ops.notification.domain.NotificationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Optional<Notification> findByIdAndRecipientUserIdAndDeletedAtIsNull(
            UUID id, UUID recipientUserId);

    List<Notification> findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID recipientUserId);

    Page<Notification> findAllByRecipientUserIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(
            UUID recipientUserId, Pageable pageable);

    long countByRecipientUserIdAndStatusAndDeletedAtIsNull(
            UUID recipientUserId, NotificationStatus status);
}
