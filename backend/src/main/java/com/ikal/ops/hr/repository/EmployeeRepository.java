package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeDocumentExpiryIndicator;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface EmployeeRepository
        extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {
    Optional<Employee> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

    List<Employee> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEmployeeNumberAsc(
            UUID ikalCompanyId);

    boolean existsByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String employeeNumber);

    Optional<Employee> findByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String employeeNumber);

    Optional<Employee> findByIkalCompanyIdAndEmailIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String email);

    /** Database-side, dynamically composed management search with stable pagination. */
    default Page<Employee> searchAccessible(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID outletId,
            UUID departmentId,
            EmployeeStatus status,
            EmployeeDocumentExpiryIndicator documentExpiryIndicator,
            String normalizedQuery,
            LocalDate today,
            LocalDate expiringThrough,
            boolean companyWide,
            Collection<UUID> allowedLegalEntityIds,
            Collection<UUID> allowedBrandIds,
            Collection<UUID> allowedOutletIds,
            Collection<UUID> allowedDepartmentIds,
            Pageable pageable) {
        return findAll(
                EmployeeSpecifications.accessible(
                        ikalCompanyId,
                        legalEntityId,
                        brandId,
                        outletId,
                        departmentId,
                        status,
                        documentExpiryIndicator,
                        normalizedQuery,
                        today,
                        expiringThrough,
                        companyWide,
                        allowedLegalEntityIds,
                        allowedBrandIds,
                        allowedOutletIds,
                        allowedDepartmentIds),
                pageable);
    }
}
