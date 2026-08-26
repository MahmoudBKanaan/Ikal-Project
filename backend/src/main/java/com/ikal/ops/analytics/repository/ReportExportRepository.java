package com.ikal.ops.analytics.repository;

import com.ikal.ops.analytics.domain.ReportExport;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportExportRepository extends JpaRepository<ReportExport, UUID> {
    Optional<ReportExport> findByIdAndIkalCompanyId(UUID id, UUID ikalCompanyId);
    Optional<ReportExport> findByIkalCompanyIdAndIdempotencyKey(UUID companyId, String key);
}
