package com.ikal.ops.notification.repository;

import com.ikal.ops.notification.domain.NotificationChannel;
import com.ikal.ops.notification.domain.NotificationTemplate;
import com.ikal.ops.notification.domain.TemplateStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationTemplateRepository
        extends JpaRepository<NotificationTemplate, UUID> {
    Optional<NotificationTemplate> findByCodeAndDeletedAtIsNull(String code);

    Optional<NotificationTemplate> findByCodeAndChannelAndStatusAndDeletedAtIsNull(
            String code, NotificationChannel channel, TemplateStatus status);

    List<NotificationTemplate> findAllByChannelAndStatusAndDeletedAtIsNullOrderByCodeAsc(
            NotificationChannel channel, TemplateStatus status);

    boolean existsByCodeAndDeletedAtIsNull(String code);

    Page<NotificationTemplate> findAllByDeletedAtIsNullOrderByCodeAsc(Pageable pageable);
}
