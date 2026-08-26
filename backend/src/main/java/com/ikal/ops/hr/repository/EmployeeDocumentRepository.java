package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.EmployeeDocument;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, UUID> {
    Optional<EmployeeDocument> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID ikalCompanyId);

    List<EmployeeDocument> findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID employeeId, UUID ikalCompanyId);

    boolean existsByFileIdAndIkalCompanyIdAndDeletedAtIsNull(UUID fileId, UUID ikalCompanyId);

    List<EmployeeDocument> findAllByEmployeeIdInAndIkalCompanyIdAndDeletedAtIsNull(
            Collection<UUID> employeeIds, UUID ikalCompanyId);
}
