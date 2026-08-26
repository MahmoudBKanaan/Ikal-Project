package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.Employee;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    Optional<Employee> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

    List<Employee> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEmployeeNumberAsc(
            UUID ikalCompanyId);

    boolean existsByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String employeeNumber);

    Optional<Employee> findByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String employeeNumber);

    Optional<Employee> findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String email);

    @Query("""
            select employee from Employee employee
            where employee.ikalCompanyId = :ikalCompanyId
              and employee.deletedAt is null
              and (:legalEntityId is null
                   or employee.legalEntityId = :legalEntityId
                   or exists (select assignment.id from EmployeeAssignment assignment
                              where assignment.employeeId = employee.id
                                and assignment.ikalCompanyId = :ikalCompanyId
                                and assignment.deletedAt is null
                                and assignment.status = com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE
                                and assignment.legalEntityId = :legalEntityId))
              and (:brandId is null
                   or employee.brandId = :brandId
                   or exists (select assignment.id from EmployeeAssignment assignment
                              where assignment.employeeId = employee.id
                                and assignment.ikalCompanyId = :ikalCompanyId
                                and assignment.deletedAt is null
                                and assignment.status = com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE
                                and assignment.brandId = :brandId))
              and (:outletId is null or exists (select assignment.id from EmployeeAssignment assignment
                                                where assignment.employeeId = employee.id
                                                  and assignment.ikalCompanyId = :ikalCompanyId
                                                  and assignment.deletedAt is null
                                                  and assignment.status = com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE
                                                  and assignment.outletId = :outletId))
              and (:departmentId is null or exists (select assignment.id from EmployeeAssignment assignment
                                                    where assignment.employeeId = employee.id
                                                      and assignment.ikalCompanyId = :ikalCompanyId
                                                      and assignment.deletedAt is null
                                                      and assignment.status = com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE
                                                      and assignment.departmentId = :departmentId))
              and (:status is null or employee.status = :status)
              and (cast(:normalizedQuery as string) is null
                   or employee.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
              and (:companyWide = true
                   or employee.legalEntityId in :allowedLegalEntityIds
                   or employee.brandId in :allowedBrandIds
                   or exists (select assignment.id from EmployeeAssignment assignment
                              where assignment.employeeId = employee.id
                                and assignment.ikalCompanyId = :ikalCompanyId
                                and assignment.deletedAt is null
                                and assignment.status = com.ikal.ops.hr.domain.EmployeeAssignmentStatus.ACTIVE
                                and (assignment.legalEntityId in :allowedLegalEntityIds
                                     or assignment.brandId in :allowedBrandIds
                                     or assignment.outletId in :allowedOutletIds
                                     or assignment.departmentId in :allowedDepartmentIds)))
              and (:documentExpiryIndicator is null
                   or (:documentExpiryIndicator = com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator.EXPIRED
                       and exists (select document.id from EmployeeDocument document
                                   where document.employeeId = employee.id
                                     and document.ikalCompanyId = :ikalCompanyId
                                     and document.deletedAt is null
                                     and (document.status = com.ikal.ops.hr.domain.DocumentStatus.EXPIRED
                                          or (document.status = com.ikal.ops.hr.domain.DocumentStatus.ACTIVE
                                              and document.expiresAt < :today))))
                   or (:documentExpiryIndicator = com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator.EXPIRING_SOON
                       and not exists (select expired.id from EmployeeDocument expired
                                       where expired.employeeId = employee.id
                                         and expired.ikalCompanyId = :ikalCompanyId
                                         and expired.deletedAt is null
                                         and (expired.status = com.ikal.ops.hr.domain.DocumentStatus.EXPIRED
                                              or (expired.status = com.ikal.ops.hr.domain.DocumentStatus.ACTIVE
                                                  and expired.expiresAt < :today)))
                       and exists (select expiring.id from EmployeeDocument expiring
                                   where expiring.employeeId = employee.id
                                     and expiring.ikalCompanyId = :ikalCompanyId
                                     and expiring.deletedAt is null
                                     and expiring.status = com.ikal.ops.hr.domain.DocumentStatus.ACTIVE
                                     and expiring.expiresAt between :today and :expiringThrough))
                   or (:documentExpiryIndicator = com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator.CURRENT
                       and exists (select currentDocument.id from EmployeeDocument currentDocument
                                   where currentDocument.employeeId = employee.id
                                     and currentDocument.ikalCompanyId = :ikalCompanyId
                                     and currentDocument.deletedAt is null
                                     and currentDocument.status = com.ikal.ops.hr.domain.DocumentStatus.ACTIVE)
                       and not exists (select alertDocument.id from EmployeeDocument alertDocument
                                       where alertDocument.employeeId = employee.id
                                         and alertDocument.ikalCompanyId = :ikalCompanyId
                                         and alertDocument.deletedAt is null
                                         and (alertDocument.status = com.ikal.ops.hr.domain.DocumentStatus.EXPIRED
                                              or (alertDocument.status = com.ikal.ops.hr.domain.DocumentStatus.ACTIVE
                                                  and alertDocument.expiresAt <= :expiringThrough))))
                   or (:documentExpiryIndicator = com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator.NONE
                       and not exists (select anyDocument.id from EmployeeDocument anyDocument
                                       where anyDocument.employeeId = employee.id
                                         and anyDocument.ikalCompanyId = :ikalCompanyId
                                         and anyDocument.deletedAt is null
                                         and anyDocument.status <> com.ikal.ops.hr.domain.DocumentStatus.REVOKED)))
            """)
    Page<Employee> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("outletId") UUID outletId,
            @Param("departmentId") UUID departmentId,
            @Param("status") com.ikal.ops.hr.domain.EmployeeStatus status,
            @Param("documentExpiryIndicator") com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator documentExpiryIndicator,
            @Param("normalizedQuery") String normalizedQuery,
            @Param("today") LocalDate today,
            @Param("expiringThrough") LocalDate expiringThrough,
            @Param("companyWide") boolean companyWide,
            @Param("allowedLegalEntityIds") Collection<UUID> allowedLegalEntityIds,
            @Param("allowedBrandIds") Collection<UUID> allowedBrandIds,
            @Param("allowedOutletIds") Collection<UUID> allowedOutletIds,
            @Param("allowedDepartmentIds") Collection<UUID> allowedDepartmentIds,
            Pageable pageable);
}
