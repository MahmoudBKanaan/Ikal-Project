package com.ikal.ops.zatca.repository;

import com.ikal.ops.zatca.domain.ZatcaSubmission;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZatcaSubmissionRepository extends JpaRepository<ZatcaSubmission, UUID> {
    List<ZatcaSubmission> findAllByInvoiceIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID invoiceId);

    Optional<ZatcaSubmission> findByIdAndDeletedAtIsNull(UUID id);
}
