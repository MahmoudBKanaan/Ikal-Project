package com.ikal.ops.file.repository;

import com.ikal.ops.file.domain.FileUploadTicket;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileUploadTicketRepository extends JpaRepository<FileUploadTicket, UUID> {
    Optional<FileUploadTicket> findByIdAndIkalCompanyId(UUID id, UUID ikalCompanyId);

    Optional<FileUploadTicket> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID ikalCompanyId);

    Optional<FileUploadTicket> findByIdAndDeletedAtIsNull(UUID id);
}
