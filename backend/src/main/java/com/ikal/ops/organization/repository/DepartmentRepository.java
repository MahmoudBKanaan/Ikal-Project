package com.ikal.ops.organization.repository;

import com.ikal.ops.organization.domain.Department;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    @Query("""
            select department
            from Department department
            where department.id = :id
              and department.ikalCompanyId = :ikalCompanyId
              and department.deletedAt is null
            """)
    Optional<Department> findAccessibleById(
            @Param("id") UUID id, @Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select department
            from Department department
            where department.ikalCompanyId = :ikalCompanyId
              and department.deletedAt is null
            order by department.nameEn asc, department.id asc
            """)
    List<Department> searchAccessible(@Param("ikalCompanyId") UUID ikalCompanyId);

    @Query("""
            select count(department) > 0
            from Department department
            where department.ikalCompanyId = :ikalCompanyId
              and lower(department.code) = lower(:code)
              and department.deletedAt is null
              and (:excludeId is null or department.id <> :excludeId)
            """)
    boolean existsByCompanyAndCode(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("code") String code,
            @Param("excludeId") UUID excludeId);
}
