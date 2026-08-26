package com.ikal.ops.vat.repository;

import com.ikal.ops.vat.domain.VatReport;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VatReportRepository extends JpaRepository<VatReport, UUID> {
    List<VatReport> findAllByLegalEntityIdAndDeletedAtIsNullOrderByPeriodStartDesc(UUID legalEntityId);

    Optional<VatReport> findByIdAndDeletedAtIsNull(UUID id);
}
