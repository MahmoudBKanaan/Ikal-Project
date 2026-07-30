package com.ikal.ops.hr.repository;

import com.ikal.ops.hr.domain.Employee;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {
    Optional<Employee> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID ikalCompanyId);

    List<Employee> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEmployeeNumberAsc(
            UUID ikalCompanyId);

    boolean existsByIkalCompanyIdAndEmployeeNumberIgnoreCaseAndDeletedAtIsNull(
            UUID ikalCompanyId, String employeeNumber);

    @Query("""
            select employee from Employee employee
            where employee.ikalCompanyId = :ikalCompanyId
              and employee.deletedAt is null
              and (:legalEntityId is null or employee.legalEntityId = :legalEntityId)
              and (:brandId is null or employee.brandId = :brandId)
              and (:status is null or employee.status = :status)
              and (cast(:normalizedQuery as string) is null
                   or employee.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
            order by employee.employeeNumber asc
            """)
    List<Employee> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("legalEntityId") UUID legalEntityId,
            @Param("brandId") UUID brandId,
            @Param("status") com.ikal.ops.hr.domain.EmployeeStatus status,
            @Param("normalizedQuery") String normalizedQuery);
}
