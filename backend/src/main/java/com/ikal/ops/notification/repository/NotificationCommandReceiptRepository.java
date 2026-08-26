package com.ikal.ops.notification.repository;

import com.ikal.ops.notification.domain.NotificationCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationCommandReceiptRepository
        extends JpaRepository<NotificationCommandReceipt, UUID> {
    @Query("select r from NotificationCommandReceipt r where r.companyId = :company and r.key = :key")
    Optional<NotificationCommandReceipt> find(@Param("company") UUID company,
            @Param("key") String key);
}
