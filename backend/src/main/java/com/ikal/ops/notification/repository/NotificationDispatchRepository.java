package com.ikal.ops.notification.repository;

import com.ikal.ops.notification.domain.NotificationDispatch;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationDispatchRepository extends JpaRepository<NotificationDispatch, UUID> {
    Optional<NotificationDispatch> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
    Page<NotificationDispatch> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID companyId, Pageable pageable);
}
