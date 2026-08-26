package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.EmployeeAssignment;
import com.ikal.ops.hr.domain.EmployeeAssignmentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeAssignmentRepository extends JpaRepository<EmployeeAssignment, UUID> {
    List<EmployeeAssignment> findAllByEmployeeIdAndIkalCompanyIdAndDeletedAtIsNullOrderByStartDateDesc(
            UUID employeeId, UUID companyId);

    Optional<EmployeeAssignment> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);

    List<EmployeeAssignment>
            findAllByEmployeeIdInAndIkalCompanyIdAndStatusAndDeletedAtIsNullOrderByStartDateDescIdAsc(
                    Collection<UUID> employeeIds,
                    UUID companyId,
                    EmployeeAssignmentStatus status);
}
