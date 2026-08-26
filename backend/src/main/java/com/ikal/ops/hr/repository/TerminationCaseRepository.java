package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.TerminationCase;
import com.ikal.ops.hr.domain.TerminationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TerminationCaseRepository extends JpaRepository<TerminationCase, UUID> {
    List<TerminationCase> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID companyId);

    List<TerminationCase>
            findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                    UUID companyId, UUID employeeId);

    Optional<TerminationCase> findByIdAndIkalCompanyIdAndDeletedAtIsNull(
            UUID id, UUID companyId);

    boolean existsByIkalCompanyIdAndEmployeeIdAndStatusInAndDeletedAtIsNull(
            UUID companyId, UUID employeeId, List<TerminationStatus> statuses);
}
