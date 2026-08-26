package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContactMessageStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, UUID> {
    Optional<ContactMessage> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

    @Query("""
            select message from ContactMessage message
            where message.ikalCompanyId = :ikalCompanyId
              and message.deletedAt is null
              and (:status is null or message.status = :status)
              and (:query is null
                   or lower(message.senderName) like lower(concat('%', :query, '%'))
                   or lower(message.senderEmail) like lower(concat('%', :query, '%'))
                   or message.senderPhone like concat('%', :query, '%')
                   or lower(message.subject) like lower(concat('%', :query, '%')))
            order by message.submittedAt desc, message.id desc
            """)
    List<ContactMessage> searchManagement(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("status") ContactMessageStatus status,
            @Param("query") String query);
}
